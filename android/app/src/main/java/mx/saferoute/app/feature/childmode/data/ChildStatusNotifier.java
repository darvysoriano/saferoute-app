package mx.saferoute.app.feature.childmode.data;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import mx.saferoute.app.MainActivity;
import mx.saferoute.app.R;
import mx.saferoute.app.core.notifications.NotificationChannels;

/**
 * Aviso permanente en el teléfono del menor (RF-018): mientras esté vinculado, una notificación
 * fija de importancia baja indica que su ubicación se usa para avisar de llegadas y salidas. Se
 * vuelve a publicar con cada latido por si el sistema la retiró.
 */
public final class ChildStatusNotifier {

  public static final int NOTIFICATION_ID = 4401;

  private ChildStatusNotifier() {}

  public static void show(Context context, String childName) {
    NotificationManagerCompat manager = NotificationManagerCompat.from(context);
    if (!manager.areNotificationsEnabled()) {
      return;
    }
    PendingIntent open =
        PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    try {
      manager.notify(
          NOTIFICATION_ID,
          new NotificationCompat.Builder(context, NotificationChannels.CHILD_STATUS)
              .setSmallIcon(R.drawable.ic_place)
              .setContentTitle(context.getString(R.string.child_notice_title))
              .setContentText(context.getString(R.string.child_notice_text, childName))
              .setStyle(new NotificationCompat.BigTextStyle().bigText(context.getString(R.string.child_notice_text, childName)))
              .setOngoing(true)
              .setSilent(true)
              .setShowWhen(false)
              .setCategory(NotificationCompat.CATEGORY_STATUS)
              .setContentIntent(open)
              .build());
    } catch (SecurityException e) {
      // Permiso de notificaciones retirado: la pantalla del modo menor sigue mostrando el aviso.
    }
  }

  public static void hide(Context context) {
    NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID);
  }
}
