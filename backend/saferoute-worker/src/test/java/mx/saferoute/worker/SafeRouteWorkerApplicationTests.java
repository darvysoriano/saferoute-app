package mx.saferoute.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kagkarlsson.scheduler.Scheduler;
import java.time.Duration;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Arranque del Worker contra un PostgreSQL real. En producción las migraciones las aplica el API;
 * aquí se habilitan para tener el esquema.
 */
@SpringBootTest(properties = "spring.flyway.enabled=true")
@Testcontainers(disabledWithoutDocker = true)
class SafeRouteWorkerApplicationTests {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired Scheduler scheduler;
  @Autowired JdbcTemplate jdbc;

  @Test
  void arranque_registraLasTareasRecurrentesDeLaVigilancia() {
    assertThat(scheduler).isNotNull();
    Awaitility.await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            assertThat(
                    jdbc.queryForObject(
                        "SELECT count(*) FROM scheduled_tasks WHERE task_name IN"
                            + " ('session-materializer', 'device-silence-check')",
                        Long.class))
                .isEqualTo(2));
  }
}
