package mx.saferoute.app.core.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

/**
 * Crea los canales CRITICAL, WARNING e INFO del tutor y el canal del aviso permanente del modo
 * menor (RF-018) al arrancar la app (idempotente).
 */
public final class NotificationChannels {

  /** Aviso permanente en el teléfono del menor: importancia baja, sin sonido (RF-018). */
  public static final String CHILD_STATUS = "child_status";

  private NotificationChannels() {}

  public static void create(Context context) {
    NotificationManager manager = context.getSystemService(NotificationManager.class);
    for (AlertChannel channel : AlertChannel.values()) {
      NotificationChannel androidChannel =
          new NotificationChannel(channel.id(), label(channel), channel.importance());
      androidChannel.setDescription(description(channel));
      androidChannel.setBypassDnd(channel.isBypassingDnd());
      manager.createNotificationChannel(androidChannel);
    }
    NotificationChannel childStatus =
        new NotificationChannel(CHILD_STATUS, "Uso de la ubicación", NotificationManager.IMPORTANCE_LOW);
    childStatus.setDescription("Muestra que la ubicación se usa para avisar de llegadas y salidas");
    childStatus.setShowBadge(false);
    manager.createNotificationChannel(childStatus);
  }

  static String label(AlertChannel channel) {
    return switch (channel) {
      case CRITICAL -> "Alertas críticas";
      case WARNING -> "Advertencias";
      case INFO -> "Avisos";
    };
  }

  static String description(AlertChannel channel) {
    return switch (channel) {
      case CRITICAL -> "Salidas, no llegadas y permisos de ubicación retirados";
      case WARNING -> "Llegadas con retraso y teléfonos sin respuesta";
      case INFO -> "Llegadas, regresos, reconexiones y batería baja";
    };
  }
}
