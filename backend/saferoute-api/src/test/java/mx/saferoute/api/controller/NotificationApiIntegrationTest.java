package mx.saferoute.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import mx.saferoute.api.error.CorrelationIdFilter;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.application.service.FamilyService;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.WatchSessionService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.infrastructure.identity.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Bandeja y tokens por HTTP (SDD §7.3, §10.4, §10.5), con el contrato de la respuesta. */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class NotificationApiIntegrationTest {

  private static final String NOTICE = "2026-10";
  private static final double LATITUDE = 19.371234;
  private static final double LONGITUDE = -99.178456;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired WebApplicationContext context;
  @Autowired CorrelationIdFilter correlationIdFilter;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  Filter springSecurityFilterChain;

  @Autowired JwtTokenService tokenService;
  @Autowired ChildService childService;
  @Autowired FamilyService familyService;
  @Autowired DestinationService destinationService;
  @Autowired WatchSessionService watchSessionService;
  @Autowired SafetyEventService safetyEventService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;

  private MockMvc mvc;
  private Guardian laura;
  private Guardian jorge;
  private ChildId sofia;
  private DeviceCredentials device;
  private UUID destinationId;

  @BeforeEach
  void setUp() {
    mvc =
        MockMvcBuilders.webAppContextSetup(context)
            .addFilters(correlationIdFilter, springSecurityFilterChain)
            .build();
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
            .orElseThrow()
            .childId();
    String code = childService.issuePairingCode(laura.id(), sofia).orElseThrow().pairingCode();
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
            .orElseThrow();
    destinationId =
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
                    List.of(sofia.value()),
                    List.of(
                        new ScheduleCommand(
                            "weekly",
                            null,
                            EnumSet.allOf(DayOfWeek.class),
                            LocalTime.of(0, 30),
                            LocalTime.of(23, 30),
                            null,
                            null))))
            .orElseThrow()
            .destinationId()
            .value();
    watchSessionService
        .openSession(
            new WatchSessionId(
                jdbc.queryForObject(
                    "SELECT watch_session_id FROM watch_session WHERE destination_id = ?"
                        + " AND window_starts_at <= now() AND window_ends_at >= now()",
                    UUID.class,
                    destinationId)))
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

  private String token(Guardian guardian) {
    Instant now = Instant.now();
    return tokenService
        .issueAccessToken(PrincipalType.GUARDIAN, guardian.id().value(), now, now)
        .value();
  }

  private static MockHttpServletRequestBuilder as(
      MockHttpServletRequestBuilder request, String jwt) {
    return request.header("Authorization", "Bearer " + jwt);
  }

  private void arrive() {
    safetyEventService
        .registerDeviceEvents(
            device.deviceId(),
            List.of(
                new DeviceEventCommand(
                    UUID.randomUUID(),
                    "GEOFENCE_DWELL",
                    destinationId,
                    Instant.now(),
                    LATITUDE,
                    LONGITUDE,
                    20.0,
                    false)))
        .orElseThrow();
  }

  /** Contrato de la bandeja: campos exactos y sin nombres ni coordenadas (RF-038, RNF-PRI-07). */
  @Test
  @Tag("RF-038")
  @Tag("RF-039")
  void getNotifications_llegada_cumpleElContratoYNoExponeDatosPersonales() throws Exception {
    arrive();

    String body =
        mvc.perform(as(get("/api/v1/me/notifications"), token(jorge)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[0].type").value("ARRIVAL"))
            .andExpect(jsonPath("$.items[0].childId").value(sofia.value().toString()))
            .andExpect(jsonPath("$.items[0].destinationId").value(destinationId.toString()))
            .andExpect(jsonPath("$.items[0].status").value("pending"))
            .andExpect(jsonPath("$.items[0].priority").value("normal"))
            .andReturn()
            .getResponse()
            .getContentAsString();

    Map<String, Object> item = JsonPath.read(body, "$.items[0]");
    assertThat(item.keySet())
        .containsExactlyInAnyOrder(
            "notificationId",
            "safetyEventId",
            "type",
            "childId",
            "destinationId",
            "occurredAt",
            "priority",
            "status",
            "isLocationUnverified",
            "readAt");
    assertThat(body).doesNotContain("Sofía", "Escuela", String.valueOf(LATITUDE), "@example.com");
  }

  @Test
  @Tag("RF-039")
  void notificaciones_leerPropiaYAjena_respondenConElContrato() throws Exception {
    arrive();
    String id =
        JsonPath.read(
            mvc.perform(as(get("/api/v1/me/notifications"), token(laura)))
                .andReturn()
                .getResponse()
                .getContentAsString(),
            "$.items[0].notificationId");

    mvc.perform(as(post("/api/v1/me/notifications/" + id + "/read"), token(laura)))
        .andExpect(status().isNoContent());
    mvc.perform(as(post("/api/v1/me/notifications/" + id + "/read"), token(jorge)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NTF-002"));
    mvc.perform(as(get("/api/v1/me/notifications"), token(laura)))
        .andExpect(jsonPath("$.items[0].readAt").isNotEmpty());
    mvc.perform(as(get("/api/v1/me/notifications?limit=0"), token(laura)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
    mvc.perform(as(get("/api/v1/me/notifications?cursor=no-uuid"), token(laura)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
  }

  /** SDD §10.5: registro, renovación y baja del token; el token se guarda una sola vez. */
  @Test
  void pushTokens_registroRenovacionYBaja() throws Exception {
    String fcmToken = "fcm-" + UUID.randomUUID();

    mvc.perform(as(put("/api/v1/me/push-tokens/" + fcmToken), token(laura)))
        .andExpect(status().isNoContent());
    mvc.perform(as(put("/api/v1/me/push-tokens/" + fcmToken), token(laura)))
        .andExpect(status().isNoContent());
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM guardian_push_token WHERE token = ?", Long.class, fcmToken))
        .isEqualTo(1);

    mvc.perform(as(delete("/api/v1/me/push-tokens/" + fcmToken), token(laura)))
        .andExpect(status().isNoContent());
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM guardian_push_token WHERE token = ?", Long.class, fcmToken))
        .isZero();

    mvc.perform(as(put("/api/v1/me/push-tokens/" + "x".repeat(501)), token(laura)))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("NTF-001"));
  }

  @Test
  void rutasDelTutor_tokenDeDispositivo_responde401() throws Exception {
    mvc.perform(as(get("/api/v1/me/notifications"), device.accessToken().value()))
        .andExpect(status().isUnauthorized());
  }
}
