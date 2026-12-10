package mx.saferoute.app.feature.childmode.data;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import dagger.hilt.android.qualifiers.ApplicationContext;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.jspecify.annotations.Nullable;

/** Lee el estado real de los permisos y la batería del teléfono del menor (RF-017, RF-042). */
@Singleton
public class PermissionChecker {

  private final Context context;

  @Inject
  public PermissionChecker(@ApplicationContext Context context) {
    this.context = context;
  }

  public PermissionSnapshot snapshot() {
    PowerManager power = context.getSystemService(PowerManager.class);
    boolean notifications =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            ? NotificationManagerCompat.from(context).areNotificationsEnabled()
            : granted(Manifest.permission.POST_NOTIFICATIONS);
    return new PermissionSnapshot(
        granted(Manifest.permission.ACCESS_COARSE_LOCATION),
        granted(Manifest.permission.ACCESS_FINE_LOCATION),
        granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
        notifications,
        power != null && power.isIgnoringBatteryOptimizations(context.getPackageName()));
  }

  /** Porcentaje de batería o nulo si el sistema no lo informa. */
  public @Nullable Integer batteryLevel() {
    BatteryManager battery = context.getSystemService(BatteryManager.class);
    if (battery == null) {
      return null;
    }
    int level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    return level < 0 || level > 100 ? null : level;
  }

  private boolean granted(String permission) {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
  }
}
