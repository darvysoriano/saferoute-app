package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceEventBatchResult;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.WatchSessionService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.session.WatchSessionId;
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
 * Vigilancia con los adaptadores reales sobre PostgreSQL 18: materialización de sesiones con sus
 * tareas de db-scheduler, eventos del dispositivo en la tabla particionada, transiciones de la
 * sesión y eventos de seguridad con deduplicación y bloqueo por menor. La ventana cubre casi todo
 * el día en una zona elegida para que contenga la hora actual.
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class SafetyEventServiceIntegrationTest {

  private static final String NOTICE = "2026-10";
  private static final double LATITUDE = 19.371234;
  private static final double LONGITUDE = -99.178456;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired SafetyEventService safetyEventService;
  @Autowired WatchSessionService watchSessionService;
  @Autowired DestinationService destinationService;
  @Autowired ChildService childService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;

  private Guardian laura;
  private FamilyGroup group;

  @BeforeEach
  void createFamily() {
    jdbc.update(
        "INSERT INTO privacy_notice (version, published_at, url)"
            + " VALUES (?, '2026-10-01T00:00:00Z', 'https://example.com/aviso')"
            + " ON CONFLICT (version) DO NOTHING",
        NOTICE);
    Instant now = Instant.now();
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
  }

  /** Zona en la que la hora local actual cae entre las 02:00 y las 21:00. */
  private static String zoneContainingNow() {
    return Stream.of("Etc/UTC", "Etc/GMT-8", "Etc/GMT+8")
        .filter(zone -> {
          int hour = Instant.now().atZone(ZoneId.of(zone)).getHour();
          return hour >= 2 && hour <= 21;
        })
        .findFirst()
        .orElseThrow();
  }

  private record Watched(ChildView child, DeviceId device, DestinationView destination) {}

  private Watched watched(String name) {
    ChildView child =
        childService
            .createChild(laura.id(), group.id(), new CreateChildCommand(name, 2016))
            .orElseThrow();
    String code =
        childService.issuePairingCode(laura.id(), child.childId()).orElseThrow().pairingCode();
    DeviceId device =
        childService
            .pairDevice(
                new PairDeviceCommand(
                    code,
                    "motorola",
                    "g54",
                    "14",
                    "1.0.0",
                    null,
                    true,
                    UUID.randomUUID().toString()))
            .orElseThrow()
            .deviceId();
    DestinationView destination =
        destinationService
            .createDestination(
                laura.id(),
                group.id(),
                new DestinationCommand(
                    "Escuela " + name,
                    "school",
                    null,
                    LATITUDE,
                    LONGITUDE,
                    150,
                    zoneContainingNow(),
                    List.of(child.childId().value()),
                    List.of(
                        new ScheduleCommand(
                            "weekly",
                            null,
                            EnumSet.allOf(DayOfWeek.class),
                            LocalTime.of(0, 30),
                            LocalTime.of(23, 30),
                            LocalTime.of(0, 45),
                            5))))
            .orElseThrow();
    return new Watched(child, device, destination);
  }

  private WatchSessionId openTodaySession(Watched watched) {
    UUID id =
        jdbc.queryForObject(
            "SELECT watch_session_id FROM watch_session WHERE destination_id = ?"
                + " AND window_starts_at <= now() AND window_ends_at >= now()",
            UUID.class,
            watched.destination().destinationId().value());
    WatchSessionId sessionId = new WatchSessionId(id);
    watchSessionService.openSession(sessionId).orElseThrow();
    return sessionId;
  }

  private static DeviceEventCommand event(Watched watched, String type, double latitude) {
    return new DeviceEventCommand(
        UUID.randomUUID(),
        type,
        watched.destination().destinationId().value(),
        Instant.now(),
        latitude,
        LONGITUDE,
        20.0,
        false);
  }

  private DeviceEventBatchResult send(Watched watched, DeviceEventCommand... events) {
    return safetyEventService.registerDeviceEvents(watched.device(), List.of(events)).orElseThrow();
  }

  private String status(WatchSessionId sessionId) {
    return jdbc.queryForObject(
        "SELECT status FROM watch_session WHERE watch_session_id = ?",
        String.class,
        sessionId.value());
  }

  private List<String> eventTypes(WatchSessionId sessionId) {
    return jdbc.queryForList(
        "SELECT t.code FROM safety_event e JOIN cat_event_type t ON t.event_type_id = e.event_type_id"
            + " WHERE e.watch_session_id = ? ORDER BY e.occurred_at, e.created_at",
        String.class,
        sessionId.value());
  }

  @Test
  @Tag("RF-024")
  void materializacion_conPersistenciaReal_creaSesionesYSusTareas() {
    Watched sofia = watched("Sofía");

    List<String> tasks =
        jdbc.queryForList(
            "SELECT DISTINCT task_name FROM scheduled_tasks WHERE task_instance IN"
                + " (SELECT watch_session_id::text FROM watch_session WHERE destination_id = ?)",
            String.class,
            sofia.destination().destinationId().value());
    assertThat(tasks).contains("window-opened", "window-closed");
    assertThat(watchSessionService.materializeUpcoming()).isZero();
  }

  @Test
  @Tag("RF-030")
  @Tag("RF-032")
  @Tag("RF-033")
  @Tag("RF-037")
  void llegadaSalidaYReingreso_conPersistenciaReal_registranCadaEventoUnaVez() {
    Watched sofia = watched("Sofía");
    WatchSessionId session = openTodaySession(sofia);
    DeviceEventCommand dwell = event(sofia, "GEOFENCE_DWELL", LATITUDE);

    assertThat(send(sofia, dwell).accepted()).containsExactly(dwell.eventId());
    assertThat(send(sofia, dwell).duplicates()).containsExactly(dwell.eventId());
    send(sofia, event(sofia, "GEOFENCE_DWELL", LATITUDE));
    assertThat(status(session)).isEqualTo("present");

    send(sofia, event(sofia, "GEOFENCE_EXIT", LATITUDE + 0.005));
    assertThat(status(session)).isEqualTo("away");
    send(sofia, event(sofia, "GEOFENCE_DWELL", LATITUDE));

    assertThat(status(session)).isEqualTo("present");
    assertThat(eventTypes(session)).containsExactly("ARRIVAL", "DEPARTURE", "RETURN");
    assertThat(
            jdbc.queryForObject(
                "SELECT processing_status FROM device_event WHERE device_event_id = ?",
                String.class,
                dwell.eventId()))
        .isEqualTo("processed");
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM device_event WHERE device_id = ?",
                Long.class,
                sofia.device().value()))
        .isEqualTo(4);
  }

  @Test
  @Tag("RF-034")
  void noLlegada_conPersistenciaReal_pasaAOverdueYLuegoLlegadaTardia() {
    Watched leo = watched("Leo");
    WatchSessionId session = openTodaySession(leo);

    safetyEventService.handleArrivalDeadline(session).orElseThrow();
    safetyEventService.handleArrivalDeadline(session).orElseThrow();
    assertThat(status(session)).isEqualTo("overdue");
    send(leo, event(leo, "GEOFENCE_DWELL", LATITUDE));

    assertThat(status(session)).isEqualTo("present");
    assertThat(eventTypes(session)).containsExactly("NO_ARRIVAL", "LATE_ARRIVAL");
    assertThat(
            jdbc.queryForObject(
                "SELECT detected_by FROM safety_event WHERE dedup_key = ?",
                String.class,
                "NO_ARRIVAL:" + session.value()))
        .isEqualTo("arrival_deadline");
  }

  /** QA-EVT-02: dos DWELL distintos en paralelo producen una sola llegada. */
  @Test
  @Tag("RF-031")
  void llegada_dosPermanenciasEnParalelo_registraUnaSola() throws Exception {
    Watched ana = watched("Ana");
    WatchSessionId session = openTodaySession(ana);
    CountDownLatch start = new CountDownLatch(1);
    List<Callable<DeviceEventBatchResult>> attempts = new ArrayList<>();
    for (int i = 0; i < 2; i++) {
      DeviceEventCommand dwell = event(ana, "GEOFENCE_DWELL", LATITUDE);
      attempts.add(() -> {
        start.await();
        return send(ana, dwell);
      });
    }
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      List<Future<DeviceEventBatchResult>> futures = new ArrayList<>();
      for (Callable<DeviceEventBatchResult> attempt : attempts) {
        futures.add(executor.submit(attempt));
      }
      start.countDown();
      for (Future<DeviceEventBatchResult> future : futures) {
        assertThat(future.get().accepted()).hasSize(1);
      }
    } finally {
      executor.shutdownNow();
    }

    assertThat(eventTypes(session)).containsExactly("ARRIVAL");
  }

  @Test
  @Tag("RF-025")
  void pausa_conPersistenciaReal_cancelaLaSesionAbiertaYBorraLasProgramadas() {
    Watched mia = watched("Mía");
    WatchSessionId session = openTodaySession(mia);

    destinationService
        .changeStatus(laura.id(), mia.destination().destinationId(), "paused")
        .orElseThrow();

    assertThat(status(session)).isEqualTo("cancelled");
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM watch_session WHERE destination_id = ? AND status = 'scheduled'",
                Long.class,
                mia.destination().destinationId().value()))
        .isZero();
  }
}
