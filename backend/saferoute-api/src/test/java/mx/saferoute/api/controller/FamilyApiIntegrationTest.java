package mx.saferoute.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import mx.saferoute.api.error.CorrelationIdFilter;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.UnitOfWork;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * API REST del grupo familiar y de los menores de punta a punta: seguridad JWT, contratos JSON,
 * códigos de estado y problem+json sobre PostgreSQL 18 (ETS §5.7).
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class FamilyApiIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired WebApplicationContext context;
  @Autowired CorrelationIdFilter correlationIdFilter;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  Filter springSecurityFilterChain;

  @Autowired JwtTokenService tokenService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;

  private MockMvc mvc;
  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;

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
    laura = guardian("laura", true);
    jorge = guardian("jorge", true);
    lauraGroup = group(laura);
    group(jorge);
  }

  private Guardian guardian(String name, boolean isVerified) {
    Instant now = Instant.now();
    Guardian guardian =
        Guardian.registerWithPassword(
            new Email(name + "." + UUID.randomUUID() + "@example.com"),
            "hash",
            new DisplayName(name),
            now);
    if (isVerified) {
      guardian.verifyEmail(now);
    }
    guardian.grantConsent(ConsentScope.TERMS, NOTICE, now);
    guardian.grantConsent(ConsentScope.CHILD_LOCATION, NOTICE, now);
    unitOfWork.inTransaction(() -> {
      guardians.save(guardian);
      return null;
    });
    return guardian;
  }

  private FamilyGroup group(Guardian owner) {
    FamilyGroup group = FamilyGroup.create(new DisplayName("Familia"), owner.id(), Instant.now());
    unitOfWork.inTransaction(() -> {
      familyGroups.save(group);
      return null;
    });
    return group;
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

  private String lauraGroupPath() {
    return "/api/v1/family-groups/" + lauraGroup.id().value();
  }

  /** Jorge acepta una invitación de Laura por la API. */
  private void joinJorge() throws Exception {
    String body =
        mvc.perform(as(post(lauraGroupPath() + "/invitations"), token(laura)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String invitationToken = JsonPath.read(body, "$.token");
    mvc.perform(as(post("/api/v1/invitations/" + invitationToken + "/accept"), token(jorge)))
        .andExpect(status().isOk());
  }

  private String createChild(String name) throws Exception {
    String body =
        mvc.perform(
                json(
                    as(post(lauraGroupPath() + "/children"), token(laura)),
                    "{\"displayName\":\"" + name + "\",\"birthYear\":2016}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.childId");
  }

  // ---------------------------------------------------------------------------------------------
  // Seguridad y contrato de errores
  // ---------------------------------------------------------------------------------------------

  @Test
  void familyGroups_sinToken_responde401ProblemJsonConCorrelacion() throws Exception {
    mvc.perform(get("/api/v1/family-groups").header(CorrelationIdFilter.HEADER, "abc-123"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(header().string(CorrelationIdFilter.HEADER, "abc-123"))
        .andExpect(jsonPath("$.code").value("AUT-001"))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.correlationId").value("abc-123"))
        .andExpect(jsonPath("$.type").value("https://api.saferoute.example/errors/AUT-001"));
  }

  @Test
  void familyGroups_tokenDeDispositivo_responde401() throws Exception {
    Instant now = Instant.now();
    String deviceToken =
        tokenService.issueAccessToken(PrincipalType.DEVICE, UUID.randomUUID(), now, now).value();

    mvc.perform(as(get("/api/v1/family-groups"), deviceToken))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUT-001"));
  }

  @Test
  void familyGroups_tokenAlterado_responde401() throws Exception {
    String tampered = token(laura).replaceAll(".$", "A") + "A";

    mvc.perform(as(get("/api/v1/family-groups"), tampered))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUT-001"));
  }

  @Test
  void familyGroups_tokenVencido_responde401() throws Exception {
    Instant past = Instant.now().minus(Duration.ofHours(1));
    String expired =
        tokenService
            .issueAccessToken(PrincipalType.GUARDIAN, laura.id().value(), past, past)
            .value();

    mvc.perform(as(get("/api/v1/family-groups"), expired)).andExpect(status().isUnauthorized());
  }

  @Test
  void rutas_identificadorNoUuid_responde400Val001() throws Exception {
    mvc.perform(as(get("/api/v1/children/no-es-uuid"), token(laura)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"))
        .andExpect(jsonPath("$.correlationId").isNotEmpty());
  }

  // ---------------------------------------------------------------------------------------------
  // RF-010, RF-013
  // ---------------------------------------------------------------------------------------------

  /** ETS RF-010: tras el registro, GET /family-groups devuelve el grupo con el tutor como owner. */
  @Test
  @Tag("RF-010")
  void getFamilyGroups_tutorPrincipal_devuelveSuGrupoComoOwner() throws Exception {
    mvc.perform(as(get("/api/v1/family-groups"), token(laura)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].familyGroupId").value(lauraGroup.id().value().toString()))
        .andExpect(jsonPath("$[0].role").value("owner"))
        .andExpect(jsonPath("$[0].memberCount").value(1));
  }

  /** QA-FAM-05, paso 1. */
  @Test
  @Tag("RF-013")
  void getFamilyGroups_tutorEnDosGrupos_devuelveAmbos() throws Exception {
    joinJorge();

    mvc.perform(as(get("/api/v1/family-groups"), token(jorge)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].role", containsInAnyOrder("owner", "member")));
    mvc.perform(as(get(lauraGroupPath()), token(jorge)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.members", hasSize(2)))
        .andExpect(jsonPath("$.members[0].email").doesNotExist());
  }

  @Test
  @Tag("RF-013")
  void patchFamilyGroup_secundario_responde403Fam003() throws Exception {
    joinJorge();

    mvc.perform(json(as(patch(lauraGroupPath()), token(jorge)), "{\"name\":\"Otro\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-003"));
    mvc.perform(json(as(patch(lauraGroupPath()), token(laura)), "{\"name\":\"Los Pérez\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Los Pérez"));
  }

  // ---------------------------------------------------------------------------------------------
  // RF-011, RF-012
  // ---------------------------------------------------------------------------------------------

  /** QA-FAM-01. */
  @Test
  @Tag("RF-011")
  void invitacion_creadaYAceptada_agregaAlTutorYNoSeReutiliza() throws Exception {
    String body =
        mvc.perform(
                json(
                    as(post(lauraGroupPath() + "/invitations"), token(laura)),
                    "{\"email\":\"abuela@example.com\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.inviteUrl", startsWith("saferoute://invitations/accept?token=")))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String invitationToken = JsonPath.read(body, "$.token");
    Instant expiresAt = Instant.parse(JsonPath.read(body, "$.expiresAt"));
    assertThat(Duration.between(Instant.now(), expiresAt))
        .isBetween(Duration.ofDays(7).minusMinutes(1), Duration.ofDays(7));

    mvc.perform(as(post("/api/v1/invitations/" + invitationToken + "/accept"), token(jorge)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("member"))
        .andExpect(jsonPath("$.memberCount").value(2));
    mvc.perform(as(post("/api/v1/invitations/" + invitationToken + "/accept"), token(jorge)))
        .andExpect(status().isGone())
        .andExpect(jsonPath("$.code").value("FAM-002"));
  }

  /** QA-FAM-03. */
  @Test
  @Tag("RF-011")
  void postInvitations_tutorSecundario_responde403Fam003() throws Exception {
    joinJorge();

    mvc.perform(as(post(lauraGroupPath() + "/invitations"), token(jorge)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-003"));
  }

  @Test
  @Tag("RF-011")
  void postInvitations_correoInvalido_responde400ConElCampo() throws Exception {
    mvc.perform(
            json(as(post(lauraGroupPath() + "/invitations"), token(laura)), "{\"email\":\"x\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"))
        .andExpect(jsonPath("$.errors[0].field").value("email"));
  }

  /** QA-FAM-04, paso 2. */
  @Test
  @Tag("RF-012")
  void deleteMember_principalRevoca_elRevocadoRecibe403Fam004() throws Exception {
    joinJorge();
    String childId = createChild("Sofía");

    mvc.perform(as(delete(lauraGroupPath() + "/members/" + jorge.id().value()), token(laura)))
        .andExpect(status().isNoContent());

    mvc.perform(as(get("/api/v1/children/" + childId), token(jorge)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-004"));
    mvc.perform(as(delete(lauraGroupPath() + "/members/" + laura.id().value()), token(laura)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("FAM-005"));
  }

  // ---------------------------------------------------------------------------------------------
  // RF-014
  // ---------------------------------------------------------------------------------------------

  /** QA-FAM-06 y QA-PRV-06 (parte del API). */
  @Test
  @Tag("RF-014")
  void menores_altaConsultaEdicionYBaja_respondenConElContrato() throws Exception {
    String childId = createChild("Sofía");

    mvc.perform(as(get(lauraGroupPath() + "/children"), token(laura)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].childId").value(childId));
    mvc.perform(as(get("/api/v1/children/" + childId), token(jorge)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-004"));
    mvc.perform(
            json(
                as(patch("/api/v1/children/" + childId), token(laura)),
                "{\"clearBirthYear\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.displayName").value("Sofía"))
        .andExpect(jsonPath("$.birthYear").doesNotExist());
    mvc.perform(
            json(
                as(patch("/api/v1/children/" + childId), token(laura)),
                "{\"displayName\":\"Sofi\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.displayName").value("Sofi"));

    mvc.perform(as(delete("/api/v1/children/" + childId), token(laura)))
        .andExpect(status().isNoContent());

    mvc.perform(as(get("/api/v1/children/" + childId), token(laura)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHD-001"));
  }

  @Test
  @Tag("RF-014")
  void postChildren_respondeCreatedConLocation() throws Exception {
    mvc.perform(
            json(
                as(post(lauraGroupPath() + "/children"), token(laura)),
                "{\"displayName\":\"Leo\"}"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", startsWith("/api/v1/children/")))
        .andExpect(jsonPath("$.birthYear").doesNotExist());
  }

  @Test
  @Tag("RF-014")
  void postChildren_datosInvalidos_responde400ConLosCampos() throws Exception {
    mvc.perform(
            json(
                as(post(lauraGroupPath() + "/children"), token(laura)),
                "{\"displayName\":\" \",\"birthYear\":1990}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"))
        .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("displayName", "birthYear")));
    mvc.perform(json(as(post(lauraGroupPath() + "/children"), token(laura)), "{no-json"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
  }

  @Test
  @Tag("RF-014")
  void deleteChild_tutorSecundario_responde403Fam003() throws Exception {
    joinJorge();
    String childId = createChild("Sofía");

    mvc.perform(as(delete("/api/v1/children/" + childId), token(jorge)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FAM-003"));
  }

  /** QA-AUT-06, paso 1. */
  @Test
  @Tag("RF-003")
  @Tag("RF-014")
  void postChildren_correoSinVerificar_responde403Aut002() throws Exception {
    Guardian pending = guardian("pend", false);
    FamilyGroup pendingGroup = group(pending);

    mvc.perform(
            json(
                as(
                    post("/api/v1/family-groups/" + pendingGroup.id().value() + "/children"),
                    token(pending)),
                "{\"displayName\":\"Leo\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("AUT-002"));
  }
}
