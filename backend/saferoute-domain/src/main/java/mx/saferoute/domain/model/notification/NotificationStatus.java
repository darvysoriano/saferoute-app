package mx.saferoute.domain.model.notification;

/** Estado de entrega. SKIPPED: el tutor desactivó ese aviso; sigue visible en la bandeja. */
public enum NotificationStatus {
  PENDING,
  SENT,
  FAILED,
  SKIPPED
}
