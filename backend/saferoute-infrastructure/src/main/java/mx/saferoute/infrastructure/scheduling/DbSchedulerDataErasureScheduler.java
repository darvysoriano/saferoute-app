package mx.saferoute.infrastructure.scheduling;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import java.time.Instant;
import mx.saferoute.application.port.DataErasureScheduler;
import mx.saferoute.domain.model.child.ChildId;

/**
 * Programa la tarea data-erasure en la tabla de db-scheduler; la ejecuta el Worker (SDD §4.7). El
 * cliente debe usar un DataSource que participe de la transacción de Spring.
 */
public final class DbSchedulerDataErasureScheduler implements DataErasureScheduler {

  public static final String TASK_NAME = "data-erasure";

  private final SchedulerClient schedulerClient;

  public DbSchedulerDataErasureScheduler(SchedulerClient schedulerClient) {
    this.schedulerClient = schedulerClient;
  }

  @Override
  public void scheduleChildErasure(ChildId childId, Instant now) {
    schedulerClient.scheduleIfNotExists(
        new TaskInstance<>(TASK_NAME, "child:" + childId.value()), now);
  }
}
