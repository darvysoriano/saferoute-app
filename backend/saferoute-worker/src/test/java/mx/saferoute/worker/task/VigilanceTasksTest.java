package mx.saferoute.worker.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.kagkarlsson.scheduler.task.TaskInstance;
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
import mx.saferoute.infrastructure.scheduling.VerificationTaskIds;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Cada tarea de la vigilancia invoca su caso de uso con la sesión de su instancia. */
class VigilanceTasksTest {

  private final WatchSessionService watchSessions = mock(WatchSessionService.class);
  private final SafetyEventService safetyEvents = mock(SafetyEventService.class);
  private final VerificationService verification = mock(VerificationService.class);
  private final VigilanceTasks tasks = new VigilanceTasks();
  private final UUID sessionId = UUID.randomUUID();

  @Test
  @Tag("RF-044")
  void windowOpened_ejecucion_abreLaSesionYProgramaElPrimerCiclo() {
    when(watchSessions.openSession(new WatchSessionId(sessionId))).thenReturn(Result.ok());

    tasks
        .windowOpenedTask(watchSessions, verification)
        .execute(new TaskInstance<>("window-opened", sessionId.toString()), null);

    verify(watchSessions).openSession(new WatchSessionId(sessionId));
    verify(verification).scheduleFirstCycle(new WatchSessionId(sessionId));
  }

  @Test
  @Tag("RF-044")
  void tareasDeVerificacion_leenSesionCicloYSolicitudDeLaInstancia() {
    WatchSessionId id = new WatchSessionId(sessionId);
    UUID request = UUID.randomUUID();
    when(verification.handleVerificationDue(id, 2))
        .thenReturn(VerificationOutcome.LOCATION_REQUESTED);
    when(verification.handleVerificationTimeout(id, 2, request))
        .thenReturn(VerificationOutcome.RETRY_LATER);
    when(verification.handleDepartureConfirmation(id)).thenReturn(VerificationOutcome.OBSOLETE);

    tasks
        .verificationDueTask(verification)
        .execute(new TaskInstance<>("verification-due", VerificationTaskIds.due(id, 2)), null);
    tasks
        .verificationTimeoutTask(verification)
        .execute(
            new TaskInstance<>("verification-timeout", VerificationTaskIds.timeout(id, 2, request)),
            null);
    tasks
        .departureConfirmationTask(verification)
        .execute(new TaskInstance<>("departure-confirmation", sessionId + ":1795480000"), null);

    verify(verification).handleVerificationDue(id, 2);
    verify(verification).handleVerificationTimeout(id, 2, request);
    verify(verification).handleDepartureConfirmation(id);
  }

  @Test
  void windowOpened_sesionNoAbierta_noProgramaVerificacion() {
    when(watchSessions.openSession(new WatchSessionId(sessionId)))
        .thenReturn(
            Result.failure(mx.saferoute.domain.error.Errors.Session.TRANSITION_NOT_ALLOWED));

    tasks
        .windowOpenedTask(watchSessions, verification)
        .execute(new TaskInstance<>("window-opened", sessionId.toString()), null);

    org.mockito.Mockito.verifyNoInteractions(verification);
  }

  @Test
  @Tag("RF-034")
  void arrivalDeadline_ejecucion_evaluaElPlazoDeLlegada() {
    when(safetyEvents.handleArrivalDeadline(new WatchSessionId(sessionId))).thenReturn(Result.ok());

    tasks
        .arrivalDeadlineTask(safetyEvents)
        .execute(new TaskInstance<>("arrival-deadline", sessionId.toString()), null);

    verify(safetyEvents).handleArrivalDeadline(new WatchSessionId(sessionId));
  }

  @Test
  void windowClosed_ejecucion_cierraLaSesion() {
    when(watchSessions.closeSession(new WatchSessionId(sessionId))).thenReturn(Result.ok());

    tasks
        .windowClosedTask(watchSessions)
        .execute(new TaskInstance<>("window-closed", sessionId.toString()), null);

    verify(watchSessions).closeSession(new WatchSessionId(sessionId));
  }

  @Test
  void sessionMaterializer_esRecurrenteCadaHora() {
    var task = tasks.sessionMaterializerTask(watchSessions);

    task.execute(new TaskInstance<>("session-materializer", "recurring"), null);

    assertThat(task.getName()).isEqualTo("session-materializer");
    verify(watchSessions).materializeUpcoming();
  }

  @Test
  @Tag("RF-039")
  void dispatchNotification_errorTransitorio_lanzaParaReintentarConEsperaExponencial() {
    NotificationService notifications = mock(NotificationService.class);
    NotificationId id = NotificationId.newId();
    when(notifications.dispatch(id)).thenReturn(DispatchOutcome.RETRY, DispatchOutcome.SENT);
    var task = tasks.dispatchNotificationTask(notifications);
    TaskInstance<Void> instance =
        new TaskInstance<>("dispatch-notification", id.value().toString());

    assertThatThrownBy(() -> task.execute(instance, null))
        .isInstanceOf(VigilanceTasks.RetryLaterException.class);
    task.execute(instance, null);

    verify(notifications, times(2)).dispatch(id);
  }

  @Test
  @Tag("RF-041")
  void deviceSilenceCheck_ejecucion_detectaDispositivosEnSilencio() {
    var task = tasks.deviceSilenceCheckTask(safetyEvents);

    task.execute(new TaskInstance<>("device-silence-check", "recurring"), null);

    verify(safetyEvents).detectSilentDevices();
  }
}
