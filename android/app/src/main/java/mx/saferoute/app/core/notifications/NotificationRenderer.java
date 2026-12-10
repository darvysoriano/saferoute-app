package mx.saferoute.app.core.notifications;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import java.time.ZoneId;

/**
 * Muestra el aviso en su canal con un enlace al detalle del evento (SDD §10.2). La etiqueta es el
 * evento: si el mismo aviso llega también por WebSocket, se reemplaza en lugar de duplicarse.
 */
public final class NotificationRenderer {

  private final Context context;
  private final AlertTextBuilder textBuilder;

  public NotificationRenderer(Context context, NameDirectory names) {
    this.context = context;
    this.textBuilder = new AlertTextBuilder(names, ZoneId.systemDefault());
  }

  public void render(AlertMessage message) {
    NotificationManagerCompat manager = NotificationManagerCompat.from(context);
    if (!manager.areNotificationsEnabled()) {
      return;
    }
    AlertText text = textBuilder.build(message);
    AlertChannel channel = message.channel();
    Intent detail =
        new Intent(Intent.ACTION_VIEW, Uri.parse("saferoute://events/" + message.safetyEventId()))
            .setPackage(context.getPackageName());
    PendingIntent open =
        PendingIntent.getActivity(
            context,
            message.safetyEventId().hashCode(),
            detail,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    NotificationCompat.Builder notification =
        new NotificationCompat.Builder(context, channel.id())
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(text.title())
            .setContentText(text.body())
            .setWhen(message.occurredAt().toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setCategory(
                channel == AlertChannel.CRITICAL
                    ? NotificationCompat.CATEGORY_ALARM
                    : NotificationCompat.CATEGORY_STATUS);
    try {
      manager.notify(message.safetyEventId(), 0, notification.build());
    } catch (SecurityException e) {
      // Permiso POST_NOTIFICATIONS retirado entre la comprobación y el aviso: queda en la bandeja.
    }
  }
}
