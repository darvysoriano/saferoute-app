package mx.saferoute.app.feature.childmode.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

/**
 * Android borra las geocercas al reiniciar el teléfono y al actualizar la app: si el modo menor
 * está vinculado, se vuelven a registrar y se reanuda el latido (SDD §5.5).
 */
@AndroidEntryPoint
public class BootReceiver extends BroadcastReceiver {

  @Inject DeviceSessionStore sessions;
  @Inject ChildModeScheduler scheduler;

  @Override
  public void onReceive(Context context, Intent intent) {
    String action = intent.getAction();
    boolean isRestart =
        Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
    if (isRestart && sessions.session() != null) {
      scheduler.startHeartbeat();
      scheduler.syncGeofences();
      scheduler.flushEvents();
    }
  }
}
