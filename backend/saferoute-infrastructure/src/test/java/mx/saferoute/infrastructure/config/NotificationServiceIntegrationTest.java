package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.dto.DispatchOutcome;
import mx.saferoute.application.dto.InboxPage;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PushTokenRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.application.service.DeviceService;
import mx.saferoute.application.service.FamilyService;
import mx.saferoute.application.service.NotificationService;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.WatchSessionService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.notification.NotificationId;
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
 * Notificaciones con los adaptadores reales sobre PostgreSQL 18: una por tutor y evento con sus
 * preferencias, la tarea dispatch-notification, el envío con LogPushSender, la bandeja con cursor,
 * los tokens y las alertas del estado del dispositivo.
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class NotificationServiceIntegrationTest {

  private static final String NOTICE = "2026-10";
  private static final double LATITUDE = 19.371234;
  private static final double LONGITUDE = -99.178456;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired NotificationService notificationService;
  @Autowired PushTokenRepository pushTokens;
  @Autowired SafetyEventService safetyEventService;
  @Autowired WatchSessionService watchSessionService;
  @Autowired DestinationService destinationService;
  @Autowired DeviceService deviceService;
  @Autowired ChildService childService;
  @Autowired FamilyService familyService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;

  private Guardian laura;
  private Guardian jorge;
  private ChildView sofia;
  private DeviceId device;
  private DestinationView school;
  private WatchSessionId session;

  @BeforeEach
  void setUp() {
    jdbc.update(
        "INSERT INTO privacy_notice (version, published_at, url)"
            + " VALUES (?, '2026-10-01T00:00:00Z', 'https://example.com/aviso')"
            + " ON CONFLICT (version) DO NOTHING",
        NOTICE);
    laura = guardian("laura");
    jorge = guardian("jorge");
    FamilyGroup group = FamilyGroup.create(new DisplayName("Familia"), laura.id(), Instant.now());
    unitOfWork.inTransaction(() -> {
      familyGroups.save(group);
      return null;
    });
    String invitation =
        familyService.createInvitation(laura.id(), group.id(), null).orElseThrow().token();
    familyService.acceptInvitation(jorge.id(), invitation).orElseThrow();
    sofia =
        childService
            .createChild(laura.id(), group.id(), new CreateChildCommand("Sofía", 2016))
            .orElseThrow();
    String code =
        childService.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
    device =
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
    school =
        destinationService
            .createDestination(
                laura.id(),
                group.id(),
                new DestinationCommand(
                    "Escuela",
                    "school",
                    null,
                    LATITUDE,
                    LONGITUDE,
                    150,
                    zoneContainingNow(),
                    List.of(sofia.childId().value()),
                    List.of(
                        new ScheduleCommand(
                            "weekly",
                            null,
                            EnumSet.allOf(DayOfWeek.class),
                            LocalTime.of(0, 30),
                            LocalTime.of(23, 30),
                            null,
                            null))))
            .orElseThrow();
    session =
        new WatchSessionId(
            jdbc.queryForObject(
                "SELECT watch_session_id FROM watch_session WHERE destination_id = ?"
                    + " AND window_starts_at <= now() AND window_ends_at >= now()",
                UUID.class,
                school.destinationId().value()));
    watchSessionService.openSession(session).orElseThrow();
    notificationService
        .registerPushToken(laura.id(), "token-laura-" + UUID.randomUUID())
        .orElseThrow();
  }

  private Guardian guardian(String name) {
    Instant now = Instant.now();
    Guardian guardian =
        Guardian.registerWithPassword(
            new Email(name + "." + UUID.randomUUID() + "@example.com"),
            "hash",
            new DisplayName(name),
            now);
    guardian.verifyEmail(now);
    guardian.grantConsent(ConsentScope.TERMS, NOTICE, now);
    guardian.grantConsent(ConsentScope.CHILD_LOCATION, NOTICE, now);
    unitOfWork.inTransaction(() -> {
      guardians.save(guardian);
      return null;
    });
    return guardian;
  }

  private static String zoneContainingNow() {
    return Stream.of("Etc/UTC", "Etc/GMT-8", "Etc/GMT+8")
        .filter(zone -> {
          int hour = Instant.now().atZone(ZoneId.of(zone)).getHour();
          return hour >= 2 && hour <= 21;
        })
        .findFirst()
        .orElseThrow();
  }

  private void arrive() {
    safetyEventService
        .registerDeviceEvents(
            device,
            List.of(
                new DeviceEventCommand(
                    UUID.randomUUID(),
                    "GEOFENCE_DWELL",
                    school.destinationId().value(),
                    Instant.now(),
                    LATITUDE,
                    LONGITUDE,
                    20.0,
                    false)))
        .orElseThrow();
  }

  private UUID notificationOf(Guardian guardian, String type) {
    return jdbc.queryForObject(
        "SELECT n.notification_id FROM notification n JOIN safety_event e ON e.safety_event_id = n.safety_event_id"
            + " JOIN cat_event_type t ON t.event_type_id = e.event_type_id WHERE n.guardian_id = ? AND t.code = ?",
        UUID.class,
        guardian.id().value(),
        type);
  }

  private String status(UUID notificationId) {
    return jdbc.queryForObject(
        "SELECT status FROM notification WHERE notification_id = ?", String.class, notificationId);
  }

  /** QA-NTF-03: una por tutor; el que desactivó el aviso la ve en la bandeja pero no se envía. */
  @Test
  @Tag("RF-039")
  @Tag("RF-053")
  void llegada_conPersistenciaReal_notificaATodosRespetandoPreferencias() {
    jdbc.update(
        "INSERT INTO notification_preference (guardian_id, event_type_id, is_enabled)"
            + " SELECT ?, event_type_id, false FROM cat_event_type WHERE code = 'ARRIVAL'",
        jorge.id().value());

    arrive();

    UUID lauraNotification = notificationOf(laura, "ARRIVAL");
    UUID jorgeNotification = notificationOf(jorge, "ARRIVAL");
    assertThat(status(lauraNotification)).isEqualTo("pending");
    assertThat(status(jorgeNotification)).isEqualTo("skipped");
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM scheduled_tasks WHERE task_name = 'dispatch-notification' AND task_instance = ?",
                Long.class,
                lauraNotification.toString()))
        .isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM scheduled_tasks WHERE task_instance = ?",
                Long.class,
                jorgeNotification.toString()))
        .isZero();

    assertThat(notificationService.dispatch(new NotificationId(lauraNotification)))
        .isEqualTo(DispatchOutcome.SENT);
    assertThat(status(lauraNotification)).isEqualTo("sent");
    assertThat(
            jdbc.queryForObject(
                "SELECT provider_message_id FROM notification WHERE notification_id = ?",
                String.class,
                lauraNotification))
        .startsWith("log-");
  }

  @Test
  @Tag("RF-039")
  void bandejaYTokens_conPersistenciaReal_paginanYSeRenuevan() {
    arrive();
    deviceService
        .reportStatus(device, new DeviceStatusCommand("always", true, true, 10, 0))
        .orElseThrow();

    InboxPage first = notificationService.inbox(jorge.id(), null, 1).orElseThrow();
    InboxPage second = notificationService.inbox(jorge.id(), first.nextCursor(), 1).orElseThrow();

    assertThat(first.items())
        .singleElement()
        .satisfies(item -> assertThat(item.type().name()).isEqualTo("BATTERY_LOW"));
    assertThat(second.items())
        .singleElement()
        .satisfies(item -> {
          assertThat(item.type().name()).isEqualTo("ARRIVAL");
          assertThat(item.childId()).isEqualTo(sofia.childId());
        });
    assertThat(
            notificationService
                .markRead(jorge.id(), first.items().getFirst().notificationId())
                .isSuccess())
        .isTrue();
    assertThat(
            notificationService
                .markRead(laura.id(), first.items().getFirst().notificationId())
                .error()
                .code())
        .isEqualTo("NTF-002");

    String token = "token-shared-" + UUID.randomUUID();
    notificationService.registerPushToken(laura.id(), token).orElseThrow();
    notificationService.registerPushToken(jorge.id(), token).orElseThrow();
    assertThat(
            jdbc.queryForObject(
                "SELECT guardian_id FROM guardian_push_token WHERE token = ?", UUID.class, token))
        .isEqualTo(jorge.id().value());
    unitOfWork.inTransaction(() -> {
      pushTokens.invalidate(token, Instant.now());
      return null;
    });
    assertThat(unitOfWork.inTransaction(() -> pushTokens.findActive(jorge.id())))
        .doesNotContain(token);
    notificationService.registerPushToken(jorge.id(), token).orElseThrow();
    assertThat(unitOfWork.inTransaction(() -> pushTokens.findActive(jorge.id()))).contains(token);
    notificationService.unregisterPushToken(jorge.id(), token).orElseThrow();
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM guardian_push_token WHERE token = ?", Long.class, token))
        .isZero();
  }

  /** RF-040 y RF-042 desde el latido; RF-041 con la detección de silencio. */
  @Test
  @Tag("RF-040")
  @Tag("RF-041")
  @Tag("RF-042")
  void alertasDelDispositivo_conPersistenciaReal_seRegistranYNotifican() {
    deviceService
        .reportStatus(device, new DeviceStatusCommand("always", true, true, 80, 0))
        .orElseThrow();
    deviceService
        .reportStatus(device, new DeviceStatusCommand("denied", false, true, 12, 0))
        .orElseThrow();
    deviceService
        .reportStatus(device, new DeviceStatusCommand("denied", false, true, 11, 0))
        .orElseThrow();
    jdbc.update(
        "UPDATE device SET last_seen_at = now() - interval '2 hours' WHERE device_id = ?",
        device.value());
    jdbc.update(
        "UPDATE watch_session SET window_starts_at = now() - interval '1 hour' WHERE watch_session_id = ?",
        session.value());

    assertThat(safetyEventService.detectSilentDevices()).isGreaterThanOrEqualTo(1);

    assertThat(
            jdbc.queryForList(
                "SELECT t.code FROM safety_event e JOIN cat_event_type t ON t.event_type_id = e.event_type_id"
                    + " WHERE e.child_id = ? ORDER BY t.code",
                String.class,
                sofia.childId().value()))
        .containsExactly("BATTERY_LOW", "DEVICE_OFFLINE", "PERMISSION_REVOKED");
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM notification n JOIN safety_event e ON e.safety_event_id = n.safety_event_id"
                    + " WHERE e.child_id = ?",
                Long.class,
                sofia.childId().value()))
        .isEqualTo(6);
    assertThat(
            jdbc.queryForObject(
                "SELECT is_offline_alerted FROM watch_session WHERE watch_session_id = ?",
                Boolean.class,
                session.value()))
        .isTrue();
  }
}
