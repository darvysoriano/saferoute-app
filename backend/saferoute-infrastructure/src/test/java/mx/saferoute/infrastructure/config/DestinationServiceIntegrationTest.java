package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceGeofences;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.application.service.DeviceService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.device.DeviceId;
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
 * Destinos con los adaptadores reales sobre PostgreSQL 18: mapeo de smallint[], numeric(9,6) y time
 * validado contra el esquema, límite de destinos activos con la consulta real y sincronización con
 * el dispositivo a través de la vinculación y el latido.
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class DestinationServiceIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired DestinationService destinationService;
  @Autowired ChildService childService;
  @Autowired DeviceService deviceService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;

  private Guardian laura;
  private FamilyGroup lauraGroup;
  private ChildView sofia;
  private ChildView leo;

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
    lauraGroup = FamilyGroup.create(new DisplayName("Familia"), laura.id(), now);
    unitOfWork.inTransaction(() -> {
      guardians.save(laura);
      familyGroups.save(lauraGroup);
      return null;
    });
    sofia = child("Sofía");
    leo = child("Leo");
  }

  private ChildView child(String name) {
    return childService
        .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand(name, 2016))
        .orElseThrow();
  }

  private static ScheduleCommand weekdays() {
    return new ScheduleCommand(
        "weekly",
        null,
        EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        LocalTime.of(7, 0),
        LocalTime.of(14, 0),
        LocalTime.of(7, 30),
        20);
  }

  private static DestinationCommand command(
      String name, List<ChildView> children, ScheduleCommand... schedules) {
    return new DestinationCommand(
        name,
        "school",
        "Av. Insurgentes Sur 1234",
        19.3712345678,
        -99.178456,
        250,
        "America/Mexico_City",
        children.stream().map(child -> child.childId().value()).toList(),
        List.of(schedules));
  }

  private DestinationView create(String name, ChildView... children) {
    return destinationService
        .createDestination(
            laura.id(), lauraGroup.id(), command(name, List.of(children), weekdays()))
        .orElseThrow();
  }

  private DeviceId pair(ChildView child) {
    String code =
        childService.issuePairingCode(laura.id(), child.childId()).orElseThrow().pairingCode();
    return childService
        .pairDevice(
            new PairDeviceCommand(
                code, "motorola", "g54", "14", "1.0.0", null, true, UUID.randomUUID().toString()))
        .orElseThrow()
        .deviceId();
  }

  @Test
  @Tag("RF-020")
  @Tag("RF-023")
  @Tag("RF-024")
  void createDestination_conPersistenciaReal_guardaYRecuperaCadaCampo() {
    ScheduleCommand once =
        new ScheduleCommand(
            "once",
            LocalDate.of(2026, 12, 5),
            null,
            LocalTime.of(9, 0),
            LocalTime.of(11, 30),
            null,
            null);

    DestinationView created =
        destinationService
            .createDestination(
                laura.id(),
                lauraGroup.id(),
                command("Escuela", List.of(sofia, leo), weekdays(), once))
            .orElseThrow();
    DestinationView loaded =
        destinationService.getDestination(laura.id(), created.destinationId()).orElseThrow();

    assertThat(loaded.latitude()).isEqualTo(19.371235);
    assertThat(loaded.radiusMeters()).isEqualTo(250);
    assertThat(loaded.childIds()).containsExactlyInAnyOrder(sofia.childId(), leo.childId());
    assertThat(loaded.schedules()).hasSize(2);
    assertThat(loaded.schedules())
        .filteredOn(schedule -> schedule.recurrenceType().equals("weekly"))
        .singleElement()
        .satisfies(schedule -> {
          assertThat(schedule.daysOfWeek())
              .containsExactlyInAnyOrder(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY);
          assertThat(schedule.expectedArrivalTime()).isEqualTo(LocalTime.of(7, 30));
          assertThat(schedule.toleranceMinutes()).isEqualTo(20);
        });
    assertThat(
            jdbc.queryForObject(
                "SELECT days_of_week::text FROM destination_schedule WHERE destination_id = ? AND recurrence_type = 'weekly'",
                String.class,
                created.destinationId().value()))
        .isEqualTo("{1,3,5}");
  }

  @Test
  @Tag("RF-025")
  void replaceDestination_conPersistenciaReal_desactivaHorariosYAsignaciones() {
    DestinationView school = create("Escuela", sofia, leo);

    destinationService
        .replaceDestination(
            laura.id(), school.destinationId(), command("Escuela", List.of(sofia), weekdays()))
        .orElseThrow();
    destinationService
        .replaceDestination(
            laura.id(), school.destinationId(), command("Escuela", List.of(sofia, leo), weekdays()))
        .orElseThrow();

    UUID id = school.destinationId().value();
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM destination_schedule WHERE destination_id = ? AND is_active",
                Long.class,
                id))
        .isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM destination_schedule WHERE destination_id = ?",
                Long.class,
                id))
        .isEqualTo(3);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM destination_child WHERE destination_id = ? AND is_active",
                Long.class,
                id))
        .isEqualTo(2);
    assertThat(
            jdbc.queryForObject(
                "SELECT config_version FROM destination WHERE destination_id = ?",
                Integer.class,
                id))
        .isEqualTo(3);
  }

  @Test
  @Tag("RF-026")
  void limite_conConsultaReal_rechazaElUndecimoYNoCuentaPausadosNiEliminados() {
    DestinationId first = create("Destino 1", sofia).destinationId();
    for (int i = 2; i <= 10; i++) {
      create("Destino " + i, sofia);
    }
    assertThat(
            destinationService
                .createDestination(
                    laura.id(), lauraGroup.id(), command("Once", List.of(sofia), weekdays()))
                .error()
                .code())
        .isEqualTo("DST-002");

    destinationService.changeStatus(laura.id(), first, "paused").orElseThrow();
    DestinationView eleventh = create("Once", sofia);
    assertThat(destinationService.changeStatus(laura.id(), first, "active").error().code())
        .isEqualTo("DST-002");

    destinationService.removeDestination(laura.id(), eleventh.destinationId()).orElseThrow();
    assertThat(destinationService.changeStatus(laura.id(), first, "active").isSuccess()).isTrue();
  }

  @Test
  @Tag("RF-027")
  void sincronizacion_conPersistenciaReal_pendienteHastaQueElLatidoConfirma() {
    DeviceId device = pair(sofia);
    DestinationView school = create("Escuela", sofia);
    assertThat(school.syncStatus())
        .singleElement()
        .satisfies(status -> assertThat(status.isSynced()).isFalse());

    DeviceGeofences config = destinationService.deviceGeofences(device).orElseThrow();
    assertThat(config.configVersion()).isEqualTo(1);
    assertThat(config.geofences())
        .extracting(DestinationView::destinationId)
        .containsExactly(school.destinationId());
    int current =
        deviceService
            .reportStatus(
                device, new DeviceStatusCommand("always", true, true, 64, config.configVersion()))
            .orElseThrow();

    assertThat(current).isEqualTo(1);
    assertThat(
            destinationService
                .getDestination(laura.id(), school.destinationId())
                .orElseThrow()
                .syncStatus())
        .singleElement()
        .satisfies(status -> assertThat(status.isSynced()).isTrue());
    assertThat(
            jdbc.queryForObject(
                "SELECT applied_config_version FROM device WHERE device_id = ?",
                Integer.class,
                device.value()))
        .isEqualTo(1);

    destinationService.changeStatus(laura.id(), school.destinationId(), "paused").orElseThrow();
    assertThat(destinationService.deviceGeofences(device).orElseThrow())
        .satisfies(after -> {
          assertThat(after.configVersion()).isEqualTo(2);
          assertThat(after.geofences()).isEmpty();
        });
    assertThat(
            destinationService
                .getDestination(laura.id(), school.destinationId())
                .orElseThrow()
                .syncStatus())
        .singleElement()
        .satisfies(status -> assertThat(status.isSynced()).isFalse());
  }
}
