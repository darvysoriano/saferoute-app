package mx.saferoute.api.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import mx.saferoute.api.error.CorrelationIdFilter;
import mx.saferoute.application.dto.CreateChildCommand;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Historial, panel y estadísticas por HTTP (RF-052, RF-043, RF-055). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class HistoryAndDashboardApiIntegrationTest {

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
  private FamilyGroup group;
  private ChildId sofia;
  private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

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
            .orElseThrow()
            .childId();
    insert("ARRIVAL", now.minus(Duration.ofHours(3)));
    insert("DEPARTURE", now.minus(Duration.ofHours(2)));
    insert("RETURN", now.minus(Duration.ofHours(1)));
  }

  private void insert(String type, Instant at) {
    jdbc.update(
        "INSERT INTO safety_event (child_id, event_type_id, occurred_at, dedup_key)"
            + " SELECT ?, event_type_id, ?, ? FROM cat_event_type WHERE code = ?",
        sofia.value(),
        Timestamp.from(at),
        type + ":" + UUID.randomUUID(),
        type);
  }

  private String token() {
    return tokenService
        .issueAccessToken(PrincipalType.GUARDIAN, laura.id().value(), now, now)
        .value();
  }

  private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request) {
    return request.header("Authorization", "Bearer " + token());
  }

  @Test
  @Tag("RF-052")
  void eventos_paginasYFiltros_respondenConElContrato() throws Exception {
    String base = "/api/v1/family-groups/" + group.id().value() + "/events";
    String first =
        mvc.perform(as(get(base + "?limit=2")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andExpect(jsonPath("$.items[0].type").value("RETURN"))
            .andExpect(jsonPath("$.items[0].childId").value(sofia.value().toString()))
            .andExpect(jsonPath("$.isRangeTruncated").value(false))
            .andExpect(jsonPath("$.availableFrom").isNotEmpty())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String cursor = JsonPath.read(first, "$.nextCursor");

    mvc.perform(as(get(base + "?limit=2&cursor=" + cursor)))
        .andExpect(jsonPath("$.items", hasSize(1)))
        .andExpect(jsonPath("$.items[0].type").value("ARRIVAL"))
        .andExpect(jsonPath("$.nextCursor").doesNotExist());
    mvc.perform(
            as(
                get(
                    "/api/v1/children/"
                        + sofia.value()
                        + "/events?type=DEPARTURE&type=RETURN&sort=asc")))
        .andExpect(
            jsonPath("$.items[*].type", org.hamcrest.Matchers.contains("DEPARTURE", "RETURN")));
    mvc.perform(as(get(base + "?from=" + now.minus(Duration.ofDays(40)))))
        .andExpect(jsonPath("$.isRangeTruncated").value(true));
  }

  @Test
  @Tag("RF-052")
  void eventos_parametrosInvalidos_responde400Val001() throws Exception {
    String base = "/api/v1/family-groups/" + group.id().value() + "/events";
    for (String query :
        new String[] {"?sort=random", "?limit=500", "?type=TELEPORT", "?from=ayer", "?cursor=@@"}) {
      mvc.perform(as(get(base + query)))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.code").value("VAL-001"));
    }
    mvc.perform(as(get("/api/v1/children/" + UUID.randomUUID() + "/events")))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHD-001"));
  }

  @Test
  @Tag("RF-043")
  @Tag("RF-055")
  void dashboardYEstadisticas_respondenConElContrato() throws Exception {
    String base = "/api/v1/family-groups/" + group.id().value();

    mvc.perform(as(get(base + "/dashboard?timeZone=UTC")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.timeZone").value("UTC"))
        .andExpect(jsonPath("$.children[0].displayName").value("Sofía"))
        .andExpect(jsonPath("$.children[0].status").value("no_window"))
        .andExpect(jsonPath("$.today.total").isNumber());
    mvc.perform(as(get(base + "/statistics?period=day&timeZone=UTC")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.period").value("day"))
        .andExpect(jsonPath("$.buckets", hasSize(31)))
        .andExpect(jsonPath("$.buckets[30].counts.total").isNumber());
    mvc.perform(as(get(base + "/statistics?period=month")))
        .andExpect(jsonPath("$.buckets[0].periodStart").isNotEmpty());
    mvc.perform(as(get(base + "/statistics?period=year")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VAL-001"));
    mvc.perform(as(get(base + "/dashboard?timeZone=-06:00"))).andExpect(status().isBadRequest());
  }
}
