package mx.saferoute.infrastructure.scheduling;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import java.time.Clock;
import mx.saferoute.application.port.NotificationTaskScheduler;
import mx.saferoute.domain.model.notification.NotificationId;

/**
 * Programa dispatch-notification para ejecución inmediata con la notificación como instancia (SDD
 * §4.7): una por notificación, aunque se programe dos veces.
 */
public final class DbSchedulerNotificationTaskScheduler implements NotificationTaskScheduler {

  public static final String TASK_NAME = "dispatch-notification";

  private final SchedulerClient schedulerClient;
  private final Clock clock;

  public DbSchedulerNotificationTaskScheduler(SchedulerClient schedulerClient, Clock clock) {
    this.schedulerClient = schedulerClient;
    this.clock = clock;
  }

  @Override
  public void scheduleDispatch(NotificationId notificationId) {
    schedulerClient.scheduleIfNotExists(
        new TaskInstance<>(TASK_NAME, notificationId.value().toString()), clock.instant());
  }
}
