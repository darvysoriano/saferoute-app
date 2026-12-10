package mx.saferoute.app.core.notifications;

import android.app.NotificationManager;

/**
 * Canales de notificación del tutor (SDD §10.2). CRITICAL suena aunque el teléfono esté en "No
 * molestar" si el tutor concedió ese acceso (RF-054); WARNING es de importancia alta; INFO usa el
 * sonido estándar.
 */
public enum AlertChannel {
  CRITICAL("critical", NotificationManager.IMPORTANCE_HIGH, true),
  WARNING("warning", NotificationManager.IMPORTANCE_HIGH, false),
  INFO("info", NotificationManager.IMPORTANCE_DEFAULT, false);

  private final String id;
  private final int importance;
  private final boolean isBypassingDnd;

  AlertChannel(String id, int importance, boolean isBypassingDnd) {
    this.id = id;
    this.importance = importance;
    this.isBypassingDnd = isBypassingDnd;
  }

  public String id() {
    return id;
  }

  public int importance() {
    return importance;
  }

  public boolean isBypassingDnd() {
    return isBypassingDnd;
  }
}
