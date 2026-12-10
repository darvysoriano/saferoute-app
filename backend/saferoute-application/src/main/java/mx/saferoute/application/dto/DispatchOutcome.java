package mx.saferoute.application.dto;

/** Resultado de la tarea dispatch-notification. */
public enum DispatchOutcome {
  /** Aceptada por FCM para al menos un teléfono del tutor. */
  SENT,
  /** La notificación ya no estaba pendiente: tarea obsoleta. */
  OBSOLETE,
  /** Error transitorio con intentos disponibles: la tarea se reintenta con espera exponencial. */
  RETRY,
  /** Sin teléfonos registrados, error permanente o intentos agotados: queda solo en la bandeja. */
  FAILED
}
