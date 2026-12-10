package mx.saferoute.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Arranque del API contra un PostgreSQL real: migraciones aplicadas y salud en UP. */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class SafeRouteApiApplicationTests {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired HealthEndpoint healthEndpoint;

  @Test
  void health_conBaseDeDatosDisponible_respondeUp() {
    assertThat(healthEndpoint.health().getStatus()).isEqualTo(Status.UP);
  }
}
