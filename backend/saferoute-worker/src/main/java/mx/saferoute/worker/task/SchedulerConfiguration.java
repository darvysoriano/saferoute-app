package mx.saferoute.worker.task;

import com.github.kagkarlsson.scheduler.Scheduler;
import com.github.kagkarlsson.scheduler.task.Task;
import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ejecutor de db-scheduler del Worker (SDD §4.7). Se configura a mano porque
 * db-scheduler-spring-boot-starter 17 depende de clases de Spring Boot 3 y con Spring Boot 4 no
 * crea el Scheduler. Registra todas las tareas definidas como beans, programa las recurrentes al
 * arrancar y empieza a sondear cuando el contexto está listo; se detiene al cerrar el contexto
 * esperando las ejecuciones en curso.
 */
@Configuration(proxyBeanMethods = false)
public class SchedulerConfiguration {

  /** Sondeo lock-and-fetch: busca más tareas al quedar libre la mitad de los hilos. */
  private static final double LOWER_LIMIT_FRACTION_OF_THREADS = 0.5;

  private static final double UPPER_LIMIT_FRACTION_OF_THREADS = 1.0;

  /**
   * db-scheduler borra a los 14 días las tareas sin manejador registrado. data-erasure ya se
   * programa (RF-063) pero su manejador todavía no existe: se conservan para no perder un borrado
   * pendiente.
   */
  private static final Duration DELETE_UNRESOLVED_AFTER = Duration.ofDays(365);

  @Bean(destroyMethod = "stop")
  Scheduler scheduler(
      DataSource dataSource,
      List<Task<?>> tasks,
      List<RecurringTask<?>> recurringTasks,
      @Value("${saferoute.scheduler.threads:20}") int threads,
      @Value("${saferoute.scheduler.polling-interval:1s}") Duration pollingInterval) {
    // startTasks también registra las recurrentes: aquí van solo las demás.
    List<Task<?>> oneTimeTasks =
        tasks.stream().filter(task -> !(task instanceof RecurringTask<?>)).toList();
    return Scheduler.create(dataSource, oneTimeTasks)
        .threads(threads)
        .pollingInterval(pollingInterval)
        .pollUsingLockAndFetch(LOWER_LIMIT_FRACTION_OF_THREADS, UPPER_LIMIT_FRACTION_OF_THREADS)
        .deleteUnresolvedAfter(DELETE_UNRESOLVED_AFTER)
        .startTasks(recurringTasks)
        .build();
  }

  @Bean
  ApplicationListener<ApplicationReadyEvent> schedulerStarter(Scheduler scheduler) {
    return event -> scheduler.start();
  }
}
