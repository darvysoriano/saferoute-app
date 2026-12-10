package mx.saferoute.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import mx.saferoute.api.error.CorrelationIdFilter;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.domain.common.DisplayName;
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
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Código de vinculación, QR, canje público y dispositivo único por HTTP (ETS §3.2.3, §5.7). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PairingApiIntegrationTest {

  private static final String NOTICE = "2026-10";

  /**
   * El límite de intentos es un bean compartido: cada canje usa una IP propia salvo que se pida.
   */
  private static final AtomicInteger NEXT_IP = new AtomicInteger(1);

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired WebApplicationContext context;
  @Autowired CorrelationIdFilter correlationIdFilter;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  Filter springSecurityFilterChain;

  @Autowired JwtTokenService tokenService;
  @Autowired JwtDecoder jwtDecoder;
  @Autowired ChildService childService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;

  private MockMvc mvc;
  private Guardian laura;
  private Guardian jorge;
  private String childId;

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
    childId =
        childService
            .createChild(laura.id(), group.id(), new CreateChildCommand("Sofía", 2016))
            .orElseThrow()
            .childId()
            .value()
            .toString();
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

  private String issueCode() throws Exception {
    String body =
        mvc.perform(
                post("/api/v1/children/" + childId + "/pairing-codes")
                    .header("Authorization", "Bearer " + token(laura)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.pairingCode");
  }

  private static String pairBody(String code, String model, boolean hasGooglePlayServices) {
    return """
    {"pairingCode":"%s","device":{"manufacturer":"motorola","model":"%s","osVersion":"14",\
    "appVersion":"1.0.0","pushToken":"fcm-token","hasGooglePlayServices":%s}}\
    """
        .formatted(code, model, hasGooglePlayServices);
  }

  private ResultActions pair(String body, String ip) throws Exception {
    return mvc.perform(
        post("/api/v1/device/pair")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body)
            .with(request -> {
              request.setRemoteAddr(ip);
              return request;
            }));
  }

  private static String newIp() {
    return "10.9.0." + NEXT_IP.getAndIncrement();
  }

  private long activeDevices() {
    return jdbc.queryForObject(
        "SELECT count(*) FROM device WHERE child_id = ?::uuid AND is_active", Long.class, childId);
  }

  @Test
  @Tag("RF-015")
  void postPairingCodes_tutor_devuelveCodigoQrYNoSeCachea() throws Exception {
    mvc.perform(
            post("/api/v1/children/" + childId + "/pairing-codes")
                .header("Authorization", "Bearer " + token(laura)))
        .andExpect(status().isCreated())
        .andExpect(header().string("Cache-Control", "no-store"))
        .andExpect(jsonPath("$.pairingCode", matchesPattern("^\\d{6}$")))
        .andExpect(jsonPath("$.qrContent", startsWith("saferoute://pair?code=")))
        .andExpect(jsonPath("$.qrImage", startsWith("data:image/png;base64,")))
        .andExpect(jsonPath("$.expiresAt").isNotEmpty());
  }

  @Test
  @Tag("RF-015")
  void postPairingCodes_tutorAjeno_responde403Fam004() throws Exception {
    mvc.perform(
            post("/api/v1/children/" + childId + "/pairing-codes")
                .header("Authorization", "Bearer " + token(jorge)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-004"));
  }

  /** QA-FAM-07 (canje y reutilización) por HTTP, sin token: la vinculación es pública. */
  @Test
  @Tag("RF-015")
  void devicePair_codigoVigente_entregaCredencialesDeDispositivoYNoSeReutiliza() throws Exception {
    String code = issueCode();

    String body =
        pair(pairBody(code, "moto g54", true), newIp())
            .andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(jsonPath("$.child.childId").value(childId))
            .andExpect(jsonPath("$.child.displayName").value("Sofía"))
            .andExpect(jsonPath("$.tokens.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.tokens.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.geofenceConfigVersion").value(0))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String accessToken = JsonPath.read(body, "$.tokens.accessToken");
    String deviceId = JsonPath.read(body, "$.deviceId");
    assertThat(jwtDecoder.decode(accessToken).getClaimAsString("scope")).isEqualTo("device");
    assertThat(jwtDecoder.decode(accessToken).getSubject()).isEqualTo(deviceId);

    mvc.perform(get("/api/v1/family-groups").header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isUnauthorized());
    pair(pairBody(code, "otro", true), newIp())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("DEV-001"));
  }

  /** QA-FAM-09 (parte del servidor). */
  @Test
  @Tag("RF-016")
  void devicePair_segundoDispositivo_dejaUnSoloDispositivoActivo() throws Exception {
    pair(pairBody(issueCode(), "moto g54", true), newIp()).andExpect(status().isOk());
    pair(pairBody(issueCode(), "pixel 8", true), newIp()).andExpect(status().isOk());

    assertThat(activeDevices()).isEqualTo(1);
  }

  /** QA-FAM-08. */
  @Test
  @Tag("RF-015")
  void devicePair_sextoIntentoErroneoDesdeLaMismaIp_responde429Dev003() throws Exception {
    String ip = newIp();
    for (int attempt = 0; attempt < 5; attempt++) {
      pair(pairBody("000000", "moto g54", true), ip)
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.code").value("DEV-001"));
    }

    pair(pairBody(issueCode(), "moto g54", true), ip)
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.code").value("DEV-003"));
  }

  /** QA-FAM-11, paso 2. */
  @Test
  @Tag("RF-017")
  void devicePair_sinGooglePlayServices_responde422Dev004() throws Exception {
    pair(pairBody(issueCode(), "p40", false), newIp())
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("DEV-004"));
  }

  @Test
  @Tag("RF-015")
  void devicePair_cuerpoIncompleto_responde400ConLosCampos() throws Exception {
    pair("{\"pairingCode\":\"123456\"}", newIp())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"))
        .andExpect(jsonPath("$.errors[0].field").value("device"));
  }

  /** QA-FAM-13 (parte del servidor). */
  @Test
  @Tag("RF-019")
  void deleteDevice_tutor_desvinculaYEsIdempotente() throws Exception {
    pair(pairBody(issueCode(), "moto g54", true), newIp()).andExpect(status().isOk());

    mvc.perform(
            delete("/api/v1/children/" + childId + "/device")
                .header("Authorization", "Bearer " + token(laura)))
        .andExpect(status().isNoContent());
    mvc.perform(
            delete("/api/v1/children/" + childId + "/device")
                .header("Authorization", "Bearer " + token(laura)))
        .andExpect(status().isNoContent());

    assertThat(activeDevices()).isZero();
  }
}
