package mx.saferoute.application.port;

import mx.saferoute.domain.model.notification.NotificationId;

/**
 * Programa la tarea dispatch-notification en la transacción en curso (SDD §4.7): si el evento se
 * revierte, no queda ninguna notificación por enviar.
 */
public interface NotificationTaskScheduler {

  void scheduleDispatch(NotificationId notificationId);
}
