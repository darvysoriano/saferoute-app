package mx.saferoute.infrastructure.scheduling;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import java.time.Instant;
import java.util.UUID;
import mx.saferoute.application.port.VerificationTaskScheduler;
import mx.saferoute.domain.model.session.WatchSessionId;

/**
 * Tareas del ciclo de verificación (SDD §9.2). La instancia lleva la sesión y el ciclo, para que
 * programar dos veces el mismo ciclo no lo duplique.
 */
public final class DbSchedulerVerificationTaskScheduler implements VerificationTaskScheduler {

  private final SchedulerClient schedulerClient;

  public DbSchedulerVerificationTaskScheduler(SchedulerClient schedulerClient) {
    this.schedulerClient = schedulerClient;
  }

  @Override
  public void scheduleVerificationDue(WatchSessionId watchSessionId, int cycle, Instant at) {
    schedule(SessionTaskNames.VERIFICATION_DUE, VerificationTaskIds.due(watchSessionId, cycle), at);
  }

  @Override
  public void scheduleVerificationTimeout(
      WatchSessionId watchSessionId, int cycle, UUID locationRequestId, Instant at) {
    schedule(
        SessionTaskNames.VERIFICATION_TIMEOUT,
        VerificationTaskIds.timeout(watchSessionId, cycle, locationRequestId),
        at);
  }

  @Override
  public void scheduleDepartureConfirmation(WatchSessionId watchSessionId, Instant at) {
    schedule(
        SessionTaskNames.DEPARTURE_CONFIRMATION,
        watchSessionId.value() + ":" + at.getEpochSecond(),
        at);
  }

  private void schedule(String taskName, String instanceId, Instant at) {
    schedulerClient.scheduleIfNotExists(new TaskInstance<>(taskName, instanceId), at);
  }
}
