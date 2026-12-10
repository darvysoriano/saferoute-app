package mx.saferoute.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import java.time.Instant;
import java.util.UUID;
import mx.saferoute.api.error.CorrelationIdFilter;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Destinos y sincronización con el dispositivo por HTTP (ETS §3.3, SDD §7.6 y §7.8). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class DestinationApiIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired WebApplicationContext context;
  @Autowired CorrelationIdFilter correlationIdFilter;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  Filter springSecurityFilterChain;

  @Autowired JwtTokenService tokenService;
  @Autowired ChildService childService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;

  private MockMvc mvc;
  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;
  private ChildId sofia;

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
    lauraGroup = FamilyGroup.create(new DisplayName("Familia"), laura.id(), Instant.now());
    FamilyGroup jorgeGroup = FamilyGroup.create(new DisplayName("Otra"), jorge.id(), Instant.now());
    unitOfWork.inTransaction(() -> {
      familyGroups.save(lauraGroup);
      familyGroups.save(jorgeGroup);
      return null;
    });
    sofia =
        childService
            .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand("Sofía", 2016))
            .orElseThrow()
            .childId();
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

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String body) {
    return request.contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private String body(String name, int radius, String expected) {
    return """
    {"name":"%s","icon":"school","address":"Av. Insurgentes Sur 1234","latitude":19.371234,
     "longitude":-99.178456,"radiusMeters":%d,"timeZoneId":"America/Mexico_City",
     "childIds":["%s"],
     "schedules":[{"recurrenceType":"weekly","daysOfWeek":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY"],
       "windowStartTime":"07:00","windowEndTime":"14:00","expectedArrivalTime":"%s","toleranceMinutes":15}]}\
    """
        .formatted(name, radius, sofia.value(), expected);
  }

  private ResultActions create(String body) throws Exception {
    return mvc.perform(
        json(
            as(
                post("/api/v1/family-groups/" + lauraGroup.id().value() + "/destinations"),
                token(laura)),
            body));
  }

  private String createdId(String name) throws Exception {
    String response =
        create(body(name, 150, "07:30"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(response, "$.destinationId");
  }

  private DeviceCredentials pairSofia() {
    String code = childService.issuePairingCode(laura.id(), sofia).orElseThrow().pairingCode();
    return childService
        .pairDevice(
            new PairDeviceCommand(
                code, "motorola", "g54", "14", "1.0.0", null, true, UUID.randomUUID().toString()))
        .orElseThrow();
  }

  /** ETS §3.3: el contrato de la respuesta 201. */
  @Test
  @Tag("RF-020")
  @Tag("RF-023")
  @Tag("RF-024")
  @Tag("RF-028")
  void postDestinations_datosValidos_responde201ConElContratoDeLaEts() throws Exception {
    create(body("Escuela", 150, "07:30"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", startsWith("/api/v1/destinations/")))
        .andExpect(jsonPath("$.familyGroupId").value(lauraGroup.id().value().toString()))
        .andExpect(jsonPath("$.icon").value("school"))
        .andExpect(jsonPath("$.radiusMeters").value(150))
        .andExpect(jsonPath("$.timeZoneId").value("America/Mexico_City"))
        .andExpect(jsonPath("$.childIds[0]").value(sofia.value().toString()))
        .andExpect(jsonPath("$.schedules[0].recurrenceType").value("weekly"))
        .andExpect(jsonPath("$.schedules[0].daysOfWeek", hasSize(5)))
        .andExpect(jsonPath("$.schedules[0].windowStartTime").value("07:00"))
        .andExpect(jsonPath("$.schedules[0].expectedArrivalTime").value("07:30"))
        .andExpect(jsonPath("$.schedules[0].nextWindowStartsAt").isNotEmpty())
        .andExpect(jsonPath("$.status").value("active"))
        .andExpect(jsonPath("$.configVersion").value(1))
        .andExpect(jsonPath("$.syncStatus[0].childId").value(sofia.value().toString()))
        .andExpect(jsonPath("$.syncStatus[0].status").value("pending"))
        .andExpect(jsonPath("$.createdAt").isNotEmpty());
  }

  /** ETS RF-021 y RF-023. */
  @Test
  @Tag("RF-021")
  @Tag("RF-023")
  void postDestinations_radioFueraDeRangoOHoraFueraDeVentana_respondeVal001YDst003()
      throws Exception {
    create(body("Escuela", 99, "07:30"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"))
        .andExpect(jsonPath("$.errors[0].field").value("radiusMeters"));
    create(body("Escuela", 150, "06:00"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("DST-003"));
    create(body("Escuela", 150, "7:30"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("schedules[0].expectedArrivalTime"));
  }

  /** ETS RF-026: el undécimo responde 422 con DST-002. */
  @Test
  @Tag("RF-026")
  void postDestinations_undecimoActivo_responde422Dst002() throws Exception {
    for (int i = 1; i <= 10; i++) {
      createdId("Destino " + i);
    }

    create(body("Once", 150, "07:30"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("DST-002"));
  }

  @Test
  @Tag("RF-025")
  void destinos_listarReemplazarPausarYEliminar_respondenConElContrato() throws Exception {
    String id = createdId("Escuela");

    mvc.perform(
            as(
                get("/api/v1/family-groups/" + lauraGroup.id().value() + "/destinations"),
                token(laura)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].destinationId", containsInAnyOrder(id)));
    mvc.perform(
            json(
                as(put("/api/v1/destinations/" + id), token(laura)),
                body("Escuela Primaria", 300, "08:00")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Escuela Primaria"))
        .andExpect(jsonPath("$.configVersion").value(2));
    mvc.perform(
            json(
                as(patch("/api/v1/destinations/" + id + "/status"), token(laura)),
                "{\"status\":\"paused\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("paused"))
        .andExpect(jsonPath("$.schedules[0].nextWindowStartsAt").doesNotExist());
    mvc.perform(as(get("/api/v1/destinations/" + id), token(jorge)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-004"));

    mvc.perform(as(delete("/api/v1/destinations/" + id), token(laura)))
        .andExpect(status().isNoContent());

    mvc.perform(as(get("/api/v1/destinations/" + id), token(laura)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("DST-001"));
  }

  /** ETS RF-027: pendiente hasta que el dispositivo confirma la configVersion. */
  @Test
  @Tag("RF-027")
  void sincronizacion_dispositivoDescargaYConfirma_elTutorVeSincronizado() throws Exception {
    DeviceCredentials device = pairSofia();
    String id = createdId("Escuela");
    String deviceToken = device.accessToken().value();

    String geofences =
        mvc.perform(as(get("/api/v1/device/geofences"), deviceToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.geofences[0].destinationId").value(id))
            .andExpect(jsonPath("$.geofences[0].radiusMeters").value(150))
            .andExpect(jsonPath("$.geofences[0].schedules[0].windowStartTime").value("07:00"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    int configVersion = JsonPath.read(geofences, "$.configVersion");

    mvc.perform(
            json(
                as(post("/api/v1/device/heartbeat"), deviceToken),
                """
                {"locationPermission":"always","isPreciseLocation":true,"isBatteryOptimizationExempt":true,
                 "batteryLevel":80,"appliedConfigVersion":%d}\
                """
                    .formatted(configVersion)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.configVersion").value(configVersion));

    mvc.perform(as(get("/api/v1/destinations/" + id), token(laura)))
        .andExpect(jsonPath("$.syncStatus[0].status").value("synced"));
  }

  @Test
  @Tag("RF-027")
  @Tag("RF-019")
  void rutasDelDispositivo_tokenDeTutorODispositivoDesvinculado_responden401() throws Exception {
    DeviceCredentials device = pairSofia();

    mvc.perform(as(get("/api/v1/device/geofences"), token(laura)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUT-001"));

    childService.unpairDevice(laura.id(), sofia).orElseThrow();

    mvc.perform(as(get("/api/v1/device/geofences"), device.accessToken().value()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("DEV-002"));
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM device WHERE child_id = ? AND is_active",
                Long.class,
                sofia.value()))
        .isZero();
  }
}
