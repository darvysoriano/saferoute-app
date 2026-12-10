package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DashboardView;
import mx.saferoute.application.dto.HistoryPage;
import mx.saferoute.application.dto.HistoryQuery;
import mx.saferoute.application.dto.StatisticsBucket;
import mx.saferoute.application.dto.StatisticsView;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.DashboardService;
import mx.saferoute.application.service.HistoryService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.infrastructure.InfrastructureTestApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Consultas SQL del historial y del panel sobre PostgreSQL 18: filtros, paginación por llave en
 * ambos sentidos, conteos del día y agrupación por día, semana y mes con date_trunc en la zona.
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class HistoryAndDashboardIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired HistoryService historyService;
  @Autowired DashboardService dashboardService;
  @Autowired ChildService childService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;

  private Guardian laura;
  private FamilyGroup group;
  private ChildView sofia;
  private ChildView leo;
  private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

  @BeforeEach
  void setUp() {
    jdbc.update(
        "INSERT INTO privacy_notice (version, published_at, url)"
            + " VALUES (?, '2026-10-01T00:00:00Z', 'https://example.com/aviso')"
            + " ON CONFLICT (version) DO NOTHING",
        NOTICE);
    laura =
        Guardian.registerWithPassword(
            new Email("laura." + UUID.randomUUID() + "@example.com"),
            "hash",
            new DisplayName("Laura"),
            now);
    laura.verifyEmail(now);
    laura.grantConsent(ConsentScope.TERMS, NOTICE, now);
    laura.grantConsent(ConsentScope.CHILD_LOCATION, NOTICE, now);
    group = FamilyGroup.create(new DisplayName("Familia"), laura.id(), now);
    unitOfWork.inTransaction(() -> {
      guardians.save(laura);
      familyGroups.save(group);
      return null;
    });
    sofia =
        childService
            .createChild(laura.id(), group.id(), new CreateChildCommand("Sofía", 2016))
            .orElseThrow();
    leo =
        childService
            .createChild(laura.id(), group.id(), new CreateChildCommand("Leo", 2018))
            .orElseThrow();
  }

  private UUID insertEvent(ChildView child, String type, Instant at, boolean withLocation) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        "INSERT INTO safety_event (safety_event_id, child_id, event_type_id, occurred_at, latitude,"
            + " longitude, accuracy_meters, detected_by, dedup_key)"
            + " SELECT ?, ?, event_type_id, ?, ?, ?, ?, 'geofence_dwell', ? FROM cat_event_type WHERE code = ?",
        id,
        child.childId().value(),
        java.sql.Timestamp.from(at),
        withLocation ? 19.371234 : null,
        withLocation ? -99.178456 : null,
        withLocation ? 20.0 : null,
        type + ":" + id,
        type);
    return id;
  }

  private HistoryPage history(HistoryQuery query) {
    return historyService.groupHistory(laura.id(), group.id(), query).orElseThrow();
  }

  @Test
  @Tag("RF-052")
  void historial_conSql_filtraOrdenaYPaginaPorLlave() {
    UUID a = insertEvent(sofia, "ARRIVAL", now.minus(Duration.ofHours(5)), true);
    UUID b = insertEvent(sofia, "DEPARTURE", now.minus(Duration.ofHours(4)), true);
    UUID c = insertEvent(leo, "ARRIVAL", now.minus(Duration.ofHours(4)), false);
    UUID d = insertEvent(sofia, "NO_ARRIVAL", now.minus(Duration.ofHours(1)), false);
    insertEvent(sofia, "ARRIVAL", now.minus(Duration.ofDays(31)), false);

    HistoryPage first = history(new HistoryQuery(null, null, Set.of(), null, null, false, null, 2));
    HistoryPage second =
        history(new HistoryQuery(null, null, Set.of(), null, null, false, first.nextCursor(), 2));
    HistoryPage onlySofiaArrivals =
        history(
            new HistoryQuery(
                sofia.childId().value(),
                null,
                Set.of("ARRIVAL", "NO_ARRIVAL"),
                null,
                null,
                true,
                null,
                10));

    assertThat(first.items()).extracting(item -> item.safetyEventId().value()).first().isEqualTo(d);
    assertThat(first.items().size() + second.items().size()).isEqualTo(4);
    assertThat(second.nextCursor()).isNull();
    assertThat(
            List.of(first, second).stream()
                .flatMap(page -> page.items().stream())
                .map(item -> item.safetyEventId().value()))
        .containsExactlyInAnyOrder(a, b, c, d);
    assertThat(onlySofiaArrivals.items())
        .extracting(item -> item.safetyEventId().value())
        .containsExactly(a, d);
    assertThat(onlySofiaArrivals.items().getFirst())
        .satisfies(item -> {
          assertThat(item.hasLocation()).isTrue();
          assertThat(item.detectedBy()).isEqualTo("geofence_dwell");
        });
  }

  @Test
  @Tag("RF-055")
  void panelYEstadisticas_conSql_cuentanEnLaZonaYPorPeriodo() {
    Instant today =
        LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(60);
    insertEvent(sofia, "ARRIVAL", today, false);
    insertEvent(leo, "ARRIVAL", today, false);
    insertEvent(sofia, "RETURN", today, false);
    insertEvent(sofia, "DEPARTURE", today.minus(Duration.ofDays(8)), false);

    DashboardView dashboard =
        dashboardService.dashboard(laura.id(), group.id(), "UTC").orElseThrow();
    StatisticsView days =
        dashboardService.statistics(laura.id(), group.id(), "day", "UTC", null, null).orElseThrow();
    StatisticsView weeks =
        dashboardService
            .statistics(laura.id(), group.id(), "week", "UTC", null, null)
            .orElseThrow();
    StatisticsView months =
        dashboardService
            .statistics(laura.id(), group.id(), "month", "UTC", null, null)
            .orElseThrow();

    assertThat(dashboard.today())
        .containsEntry(SafetyEventType.ARRIVAL, 2L)
        .containsEntry(SafetyEventType.RETURN, 1L);
    assertThat(dashboard.children()).hasSize(2);
    assertThat(days.buckets().getLast().count(SafetyEventType.ARRIVAL)).isEqualTo(2);
    assertThat(days.buckets().stream().mapToLong(StatisticsBucket::total).sum()).isEqualTo(4);
    assertThat(weeks.buckets().stream().mapToLong(StatisticsBucket::total).sum()).isEqualTo(4);
    assertThat(months.buckets().stream().mapToLong(StatisticsBucket::total).sum()).isEqualTo(4);
    assertThat(weeks.buckets())
        .allSatisfy(bucket ->
            assertThat(bucket.periodStart().getDayOfWeek()).isEqualTo(java.time.DayOfWeek.MONDAY));
  }
}
