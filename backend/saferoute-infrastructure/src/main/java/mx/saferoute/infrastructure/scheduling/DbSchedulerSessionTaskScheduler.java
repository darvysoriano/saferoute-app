package mx.saferoute.infrastructure.scheduling;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import java.time.Instant;
import mx.saferoute.application.port.SessionTaskScheduler;
import mx.saferoute.domain.model.session.WatchSessionId;

/**
 * Programa las tareas de una sesión en scheduled_tasks con la sesión como identificador de
 * instancia: programar dos veces no duplica (SDD §4.7). El cliente debe usar un DataSource que
 * participe de la transacción de Spring.
 */
public final class DbSchedulerSessionTaskScheduler implements SessionTaskScheduler {

  private final SchedulerClient schedulerClient;

  public DbSchedulerSessionTaskScheduler(SchedulerClient schedulerClient) {
    this.schedulerClient = schedulerClient;
  }

  @Override
  public void scheduleWindowOpened(WatchSessionId watchSessionId, Instant at) {
    schedule(SessionTaskNames.WINDOW_OPENED, watchSessionId, at);
  }

  @Override
  public void scheduleArrivalDeadline(WatchSessionId watchSessionId, Instant at) {
    schedule(SessionTaskNames.ARRIVAL_DEADLINE, watchSessionId, at);
  }

  @Override
  public void scheduleWindowClosed(WatchSessionId watchSessionId, Instant at) {
    schedule(SessionTaskNames.WINDOW_CLOSED, watchSessionId, at);
  }

  private void schedule(String taskName, WatchSessionId watchSessionId, Instant at) {
    schedulerClient.scheduleIfNotExists(
        new TaskInstance<>(taskName, watchSessionId.value().toString()), at);
  }
}
