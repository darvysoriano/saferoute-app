package mx.saferoute.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.Filter;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import mx.saferoute.api.error.CorrelationIdFilter;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.DestinationService;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** POST /device/events por HTTP (SDD §7.8): lote, deduplicación, rechazo y llegada registrada. */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class VigilanceApiIntegrationTest {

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
  @Autowired DestinationService destinationService;
  @Autowired WatchSessionService watchSessionService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;

  private MockMvc mvc;
  private Guardian laura;
  private ChildId sofia;
  private UUID destinationId;
  private WatchSessionId session;
  private DeviceCredentials device;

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
    FamilyGroup group = FamilyGroup.create(new DisplayName("Familia"), laura.id(), now);
    unitOfWork.inTransaction(() -> {
      guardians.save(laura);
      familyGroups.save(group);
      return null;
    });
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
    session =
        new WatchSessionId(
            jdbc.queryForObject(
                "SELECT watch_session_id FROM watch_session WHERE destination_id = ?"
                    + " AND window_starts_at <= now() AND window_ends_at >= now()",
                UUID.class,
                destinationId));
    watchSessionService.openSession(session).orElseThrow();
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

  private String dwell(UUID eventId) {
    return """
    {"eventId":"%s","type":"GEOFENCE_DWELL","destinationId":"%s","occurredAt":"%s",
     "location":{"latitude":%s,"longitude":%s,"accuracyMeters":18.5,"isMock":false},"batteryLevel":64}\
    """
        .formatted(eventId, destinationId, Instant.now(), LATITUDE, LONGITUDE);
  }

  private ResultActions send(String token, String events) throws Exception {
    return mvc.perform(
        post("/api/v1/device/events")
            .header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"events\":[" + events + "]}"));
  }

  /**
   * RF-030, RF-037: llegada registrada; el reenvío vuelve como duplicado; el inválido, rechazado.
   */
  @Test
  @Tag("RF-030")
  @Tag("RF-037")
  void deviceEvents_lote_aceptaDeduplicaYRechaza() throws Exception {
    UUID arrival = UUID.randomUUID();
    UUID invalid = UUID.randomUUID();
    String token = device.accessToken().value();

    send(
            token,
            dwell(arrival)
                + ",{\"eventId\":\""
                + invalid
                + "\",\"type\":\"TELEPORT\",\"occurredAt\":\""
                + Instant.now()
                + "\"}")
        .andExpect(status().isAccepted())
        .andExpect(jsonPath("$.accepted[0]").value(arrival.toString()))
        .andExpect(jsonPath("$.rejected[0].eventId").value(invalid.toString()))
        .andExpect(jsonPath("$.rejected[0].code").value("VAL-001"));
    send(token, dwell(arrival))
        .andExpect(status().isAccepted())
        .andExpect(jsonPath("$.duplicates[0]").value(arrival.toString()))
        .andExpect(jsonPath("$.accepted").isEmpty());

    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM watch_session WHERE watch_session_id = ?",
                String.class,
                session.value()))
        .isEqualTo("present");
    assertThat(
            jdbc.queryForList(
                "SELECT t.code FROM safety_event e JOIN cat_event_type t ON t.event_type_id = e.event_type_id"
                    + " WHERE e.watch_session_id = ?",
                String.class,
                session.value()))
        .containsExactly("ARRIVAL");
  }

  @Test
  void deviceEvents_tokenDeTutorODispositivoDesvinculado_responde401() throws Exception {
    Instant now = Instant.now();
    String guardianToken =
        tokenService.issueAccessToken(PrincipalType.GUARDIAN, laura.id().value(), now, now).value();

    send(guardianToken, dwell(UUID.randomUUID())).andExpect(status().isUnauthorized());

    childService.unpairDevice(laura.id(), sofia).orElseThrow();
    send(device.accessToken().value(), dwell(UUID.randomUUID()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("DEV-002"));
  }

  @Test
  void deviceEvents_loteDeMasDeCien_responde400() throws Exception {
    String events =
        String.join(",", Stream.generate(() -> dwell(UUID.randomUUID())).limit(101).toList());

    send(device.accessToken().value(), events)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
  }
}
