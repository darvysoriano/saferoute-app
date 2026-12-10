package mx.saferoute.api.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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
import java.util.UUID;
import mx.saferoute.api.error.CorrelationIdFilter;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Cuenta, perfil, consentimientos y preferencias por HTTP (RF-001 a RF-006, RF-053, RF-060). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class AccountApiIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired WebApplicationContext context;
  @Autowired CorrelationIdFilter correlationIdFilter;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  Filter springSecurityFilterChain;

  @Autowired JdbcTemplate jdbc;

  private MockMvc mvc;
  private String email;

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
    email = "laura." + UUID.randomUUID() + "@example.com";
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String body) {
    return request.contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private MvcResult register() throws Exception {
    return mvc.perform(
            json(
                post("/api/v1/auth/register"),
                """
                {"email":"%s","password":"Escuela2026","displayName":"Laura",
                 "acceptedPrivacyNoticeVersion":"%s"}\
                """
                    .formatted(email, NOTICE)))
        .andExpect(status().isCreated())
        .andReturn();
  }

  private static String read(MvcResult result, String path) throws Exception {
    return JsonPath.read(result.getResponse().getContentAsString(), path);
  }

  @Test
  @Tag("RF-001")
  @Tag("RF-060")
  void registroEInicioDeSesion_devuelvenTokensYPerfil() throws Exception {
    mvc.perform(get("/api/v1/privacy/notice"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(NOTICE))
        .andExpect(jsonPath("$.url").value("https://example.com/aviso"));

    MvcResult registered = register();
    org.assertj.core.api.Assertions.assertThat(registered.getResponse().getHeader("Cache-Control"))
        .contains("no-store");
    org.assertj.core.api.Assertions.assertThat(read(registered, "$.guardian.email"))
        .isEqualTo(email);
    org.assertj.core.api.Assertions.assertThat(read(registered, "$.tokens.tokenType"))
        .isEqualTo("Bearer");
    org.assertj.core.api.Assertions.assertThat(read(registered, "$.familyGroupId")).isNotBlank();

    mvc.perform(
            json(
                post("/api/v1/auth/login"),
                "{\"email\":\"%s\",\"password\":\"Escuela2026\"}".formatted(email)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.guardian.displayName").value("Laura"))
        .andExpect(jsonPath("$.guardian.isEmailVerified").value(false))
        .andExpect(jsonPath("$.isNewAccount").value(false))
        .andExpect(
            header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
  }

  @Test
  @Tag("RF-001")
  @Tag("RF-005")
  void registroEInicioDeSesion_errores_problemJson() throws Exception {
    register();
    String body =
        "{\"email\":\"%s\",\"password\":\"%s\",\"displayName\":\"Laura\",\"acceptedPrivacyNoticeVersion\":\"%s\"}";
    mvc.perform(json(post("/api/v1/auth/register"), body.formatted(email, "Escuela2026", NOTICE)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("AUT-004"));
    mvc.perform(
            json(post("/api/v1/auth/register"), body.formatted("otro" + email, "corta", NOTICE)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
    mvc.perform(
            json(
                post("/api/v1/auth/register"),
                body.formatted("otro" + email, "Escuela2026", "2025-01")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PRV-001"));
    mvc.perform(
            json(
                post("/api/v1/auth/login"),
                "{\"email\":\"%s\",\"password\":\"Otra2026x\"}".formatted(email)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUT-001"));
    mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized());
  }

  @Test
  @Tag("RF-060")
  @Tag("RF-053")
  void perfilConsentimientosYPreferencias_conSesion() throws Exception {
    String token = read(register(), "$.tokens.accessToken");
    String bearer = "Bearer " + token;

    mvc.perform(get("/api/v1/me").header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.currentPrivacyNoticeVersion").value(NOTICE))
        .andExpect(jsonPath("$.pendingConsents", hasItem("child_location")));
    mvc.perform(
            json(
                    post("/api/v1/me/consents"),
                    "{\"privacyNoticeVersion\":\"%s\",\"scopes\":[\"child_location\"]}"
                        .formatted(NOTICE))
                .header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pendingConsents", hasSize(0)));
    mvc.perform(
            json(
                    post("/api/v1/me/consents"),
                    "{\"privacyNoticeVersion\":\"%s\",\"scopes\":[\"magic\"]}".formatted(NOTICE))
                .header("Authorization", bearer))
        .andExpect(jsonPath("$.code").value("VAL-001"));
    mvc.perform(
            json(
                    patch("/api/v1/me"),
                    "{\"displayName\":\"Laura M.\",\"phoneNumber\":\"+5215512345678\"}")
                .header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.displayName").value("Laura M."))
        .andExpect(jsonPath("$.phoneNumber").value("+5215512345678"));

    mvc.perform(get("/api/v1/me/notification-preferences").header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.preferences[?(@.eventType=='DEPARTURE')].isPriority", hasItem(true)));
    mvc.perform(
            json(
                    put("/api/v1/me/notification-preferences"),
                    "{\"preferences\":[{\"eventType\":\"ARRIVAL\",\"isEnabled\":false,\"isPriority\":false}]}")
                .header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.preferences[?(@.eventType=='ARRIVAL')].isEnabled", hasItem(false)))
        .andExpect(jsonPath("$.preferences[?(@.eventType=='ARRIVAL')].isDefault", hasItem(false)));
    mvc.perform(
            json(
                    put("/api/v1/me/notification-preferences"),
                    "{\"preferences\":[{\"eventType\":\"TELEPORT\",\"isEnabled\":true,\"isPriority\":false}]}")
                .header("Authorization", bearer))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
    mvc.perform(post("/api/v1/auth/email/resend").header("Authorization", bearer))
        .andExpect(status().isAccepted());
  }

  @Test
  @Tag("RF-004")
  @Tag("RF-006")
  void tokensRecuperacionYEliminacion() throws Exception {
    MvcResult registered = register();
    String refresh = read(registered, "$.tokens.refreshToken");

    MvcResult rotated =
        mvc.perform(
                json(post("/api/v1/auth/refresh"), "{\"refreshToken\":\"%s\"}".formatted(refresh)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();
    mvc.perform(json(post("/api/v1/auth/refresh"), "{\"refreshToken\":\"%s\"}".formatted(refresh)))
        .andExpect(status().isUnauthorized());
    mvc.perform(
            json(
                post("/api/v1/auth/logout"),
                "{\"refreshToken\":\"%s\"}".formatted(read(rotated, "$.refreshToken"))))
        .andExpect(status().isNoContent());

    mvc.perform(json(post("/api/v1/auth/email/verify"), "{\"token\":\"no-existe\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("AUT-006"));
    mvc.perform(json(post("/api/v1/auth/password/forgot"), "{\"email\":\"nadie@example.com\"}"))
        .andExpect(status().isAccepted());
    mvc.perform(
            json(
                post("/api/v1/auth/password/reset"),
                "{\"token\":\"no-existe\",\"newPassword\":\"Nueva2026x\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("AUT-006"));

    String fresh =
        read(
            mvc.perform(
                    json(
                        post("/api/v1/auth/login"),
                        "{\"email\":\"%s\",\"password\":\"Escuela2026\"}".formatted(email)))
                .andReturn(),
            "$.tokens.accessToken");
    mvc.perform(delete("/api/v1/me").header("Authorization", "Bearer " + fresh))
        .andExpect(status().isAccepted());
    mvc.perform(
            json(
                post("/api/v1/auth/login"),
                "{\"email\":\"%s\",\"password\":\"Escuela2026\"}".formatted(email)))
        .andExpect(status().isUnauthorized());
  }
}
