package mx.saferoute.worker.task;

import com.github.kagkarlsson.scheduler.task.FailureHandler;
import com.github.kagkarlsson.scheduler.task.TaskInstance;
import com.github.kagkarlsson.scheduler.task.helper.OneTimeTask;
import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import com.github.kagkarlsson.scheduler.task.schedule.FixedDelay;
import java.time.Duration;
import java.util.UUID;
import mx.saferoute.application.dto.DispatchOutcome;
import mx.saferoute.application.dto.VerificationOutcome;
import mx.saferoute.application.service.NotificationService;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.VerificationService;
import mx.saferoute.application.service.WatchSessionService;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.notification.NotificationId;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.infrastructure.scheduling.SessionTaskNames;
import mx.saferoute.infrastructure.scheduling.VerificationTaskIds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Tareas de db-scheduler de la vigilancia y las notificaciones (SDD §4.7). Las de una sesión llevan
 * su identificador como instancia; cada servicio comprueba el estado y descarta las tareas
 * obsoletas, así que una ejecución repetida no tiene efecto.
 */
@Configuration(proxyBeanMethods = false)
public class VigilanceTasks {

  private static final Logger LOG = LoggerFactory.getLogger(VigilanceTasks.class);

  /** La materialización cubre 36 horas; cada hora basta para no perder ventanas (SDD §4.6). */
  static final Duration MATERIALIZATION_INTERVAL = Duration.ofHours(1);

  /** Abre la sesión y programa el primer ciclo de verificación (RF-044, SDD §9.2). */
  @Bean
  OneTimeTask<Void> windowOpenedTask(
      WatchSessionService watchSessions, VerificationService verification) {
    return Tasks.oneTime(SessionTaskNames.WINDOW_OPENED)
        .execute((instance, context) -> {
          Result<Void> opened = watchSessions.openSession(sessionId(instance));
          logFailure(instance, opened);
          if (opened.isSuccess()) {
            verification.scheduleFirstCycle(sessionId(instance));
          }
        });
  }

  @Bean
  OneTimeTask<Void> verificationDueTask(VerificationService verification) {
    return Tasks.oneTime(SessionTaskNames.VERIFICATION_DUE)
        .execute((instance, context) ->
            logOutcome(
                instance,
                verification.handleVerificationDue(
                    VerificationTaskIds.session(instance.getId()),
                    VerificationTaskIds.cycle(instance.getId()))));
  }

  @Bean
  OneTimeTask<Void> verificationTimeoutTask(VerificationService verification) {
    return Tasks.oneTime(SessionTaskNames.VERIFICATION_TIMEOUT)
        .execute((instance, context) ->
            logOutcome(
                instance,
                verification.handleVerificationTimeout(
                    VerificationTaskIds.session(instance.getId()),
                    VerificationTaskIds.cycle(instance.getId()),
                    VerificationTaskIds.locationRequest(instance.getId()))));
  }

  @Bean
  OneTimeTask<Void> departureConfirmationTask(VerificationService verification) {
    return Tasks.oneTime(SessionTaskNames.DEPARTURE_CONFIRMATION)
        .execute((instance, context) ->
            logOutcome(
                instance,
                verification.handleDepartureConfirmation(
                    VerificationTaskIds.session(instance.getId()))));
  }

  /** Particiones mensuales de device_event y location_sample (SDD §4.7, migración V8). */
  static final Duration PARTITION_MAINTENANCE_INTERVAL = Duration.ofDays(1);

  @Bean
  RecurringTask<Void> partitionMaintenanceTask(JdbcTemplate jdbc) {
    return Tasks.recurring(
            SessionTaskNames.PARTITION_MAINTENANCE, FixedDelay.of(PARTITION_MAINTENANCE_INTERVAL))
        .execute((instance, context) -> {
          Integer created =
              jdbc.queryForObject("SELECT ensure_monthly_partitions(3)", Integer.class);
          if (created != null && created > 0) {
            LOG.info("Particiones mensuales creadas: {}", created);
          }
        });
  }

  /** Métrica de la verificación por resultado (SDD §9.4, saferoute.verification.outcome). */
  private static void logOutcome(TaskInstance<?> instance, VerificationOutcome outcome) {
    LOG.info("Tarea {} resultado {}", instance.getTaskName(), outcome);
  }

  @Bean
  OneTimeTask<Void> arrivalDeadlineTask(SafetyEventService safetyEvents) {
    return Tasks.oneTime(SessionTaskNames.ARRIVAL_DEADLINE)
        .execute((instance, context) ->
            logFailure(instance, safetyEvents.handleArrivalDeadline(sessionId(instance))));
  }

  @Bean
  OneTimeTask<Void> windowClosedTask(WatchSessionService watchSessions) {
    return Tasks.oneTime(SessionTaskNames.WINDOW_CLOSED)
        .execute((instance, context) ->
            logFailure(instance, watchSessions.closeSession(sessionId(instance))));
  }

  @Bean
  RecurringTask<Void> sessionMaterializerTask(WatchSessionService watchSessions) {
    return Tasks.recurring(
            SessionTaskNames.SESSION_MATERIALIZER, FixedDelay.of(MATERIALIZATION_INTERVAL))
        .execute((instance, context) -> {
          int created = watchSessions.materializeUpcoming();
          LOG.info("Sesiones materializadas: {}", created);
        });
  }

  /** Primer reintento de un envío a FCM con error transitorio; cada reintento duplica la espera. */
  static final Duration DISPATCH_RETRY_DELAY = Duration.ofSeconds(30);

  static final double DISPATCH_BACKOFF_RATE = 2.0;

  /** RF-041: la alerta sale a más tardar 5 minutos después de cumplir 30 minutos sin contacto. */
  static final Duration SILENCE_CHECK_INTERVAL = Duration.ofMinutes(5);

  /**
   * Envío de una notificación a FCM (SDD §10.3). Un error transitorio lanza {@link
   * RetryLaterException} y db-scheduler reprograma la tarea con espera exponencial (30 s, 60 s, 120
   * s…); el agregado deja de reintentar al quinto intento.
   */
  @Bean
  OneTimeTask<Void> dispatchNotificationTask(NotificationService notifications) {
    return Tasks.oneTime(SessionTaskNames.DISPATCH_NOTIFICATION)
        .onFailure(
            new FailureHandler.ExponentialBackoffFailureHandler<>(
                DISPATCH_RETRY_DELAY, DISPATCH_BACKOFF_RATE))
        .execute((instance, context) -> {
          NotificationId id = new NotificationId(UUID.fromString(instance.getId()));
          if (notifications.dispatch(id) == DispatchOutcome.RETRY) {
            throw new RetryLaterException();
          }
        });
  }

  @Bean
  RecurringTask<Void> deviceSilenceCheckTask(SafetyEventService safetyEvents) {
    return Tasks.recurring(
            SessionTaskNames.DEVICE_SILENCE_CHECK, FixedDelay.of(SILENCE_CHECK_INTERVAL))
        .execute((instance, context) -> {
          int alerted = safetyEvents.detectSilentDevices();
          if (alerted > 0) {
            LOG.info("Alertas de dispositivo sin conexión: {}", alerted);
          }
        });
  }

  /** Error transitorio de FCM: la tarea se reintenta más tarde. */
  static final class RetryLaterException extends RuntimeException {
    RetryLaterException() {
      super("Envío a FCM con error transitorio; se reintenta con espera exponencial");
    }
  }

  private static WatchSessionId sessionId(TaskInstance<?> instance) {
    return new WatchSessionId(UUID.fromString(instance.getId()));
  }

  /**
   * Un resultado fallido es una transición que la máquina de estados no permite: se registra con su
   * código y no se reintenta, porque repetirla daría lo mismo.
   */
  private static void logFailure(TaskInstance<?> instance, Result<Void> result) {
    if (result.isFailure()) {
      LOG.warn("Tarea {} sin efecto: {}", instance.getTaskName(), result.error().code());
    }
  }
}
