package mx.saferoute.api.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Genera el documento OpenAPI con springdoc y lo compara con la copia versionada en
 * docs/api/openapi.yaml: un cambio de contrato sin regenerar la copia rompe el build. Para
 * regenerarla: {@code mvn -pl saferoute-api -am verify -Dtest=OpenApiDocumentTest
 * -Dsurefire.failIfNoSpecifiedTests=false -Dopenapi.update=true}.
 */
@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
@Testcontainers(disabledWithoutDocker = true)
class OpenApiDocumentTest {

  private static final Path COMMITTED = Path.of("..", "..", "docs", "api", "openapi.yaml");

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired WebApplicationContext context;

  @Test
  void openApi_documentoGenerado_coincideConLaCopiaVersionada() throws Exception {
    MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
    String generated =
        mvc.perform(get("/v3/api-docs.yaml"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);

    assertThat(generated)
        .contains("openapi: 3.1")
        .contains("bearerAuth")
        .contains("/api/v1/family-groups/{familyGroupId}/destinations")
        .contains("operationId: createDestination")
        .contains("operationId: pairDevice")
        .contains("application/problem+json");

    if (Boolean.getBoolean("openapi.update") || !Files.exists(COMMITTED)) {
      Files.createDirectories(COMMITTED.getParent());
      Files.writeString(COMMITTED, generated, StandardCharsets.UTF_8);
    }
    assertThat(generated)
        .as("docs/api/openapi.yaml está desactualizado; regenéralo con -Dopenapi.update=true")
        .isEqualTo(Files.readString(COMMITTED, StandardCharsets.UTF_8));
  }
}
