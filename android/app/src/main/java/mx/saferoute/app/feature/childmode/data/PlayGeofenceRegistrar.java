package mx.saferoute.app.feature.childmode.data;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Tasks;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Geocercas de Google Play Services según la ETS §2.4.3 y el SDD §5.5: por destino, una de
 * permanencia en el radio ({@code dst:{id}:in}, DWELL tras 60 s) y una de salida en el radio más la
 * histéresis de 50 m ({@code dst:{id}:out}, EXIT). Sin GPS continuo: respuesta en 30 s.
 */
public final class PlayGeofenceRegistrar implements GeofenceRegistrar {

  static final int DWELL_DELAY_MILLIS = 60_000;
  static final int RESPONSIVENESS_MILLIS = 30_000;
  static final int DEPARTURE_HYSTERESIS_METERS = 50;
  private static final long TIMEOUT_SECONDS = 20;

  private final Context context;
  private final GeofencingClient client;

  public PlayGeofenceRegistrar(Context context) {
    this.context = context.getApplicationContext();
    this.client = LocationServices.getGeofencingClient(this.context);
  }

  @Override
  @SuppressLint("MissingPermission") // Se verifica abajo con hasPermission().
  public boolean replaceAll(List<GeofenceSpec> specs) {
    if (!hasPermission()) {
      return false;
    }
    try {
      Tasks.await(client.removeGeofences(pendingIntent()), TIMEOUT_SECONDS, TimeUnit.SECONDS);
      if (specs.isEmpty()) {
        return true;
      }
      GeofencingRequest request =
          new GeofencingRequest.Builder()
              .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_DWELL)
              .addGeofences(geofences(specs))
              .build();
      Tasks.await(client.addGeofences(request, pendingIntent()), TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return true;
    } catch (ExecutionException | TimeoutException e) {
      return false;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  @Override
  public void clear() {
    client.removeGeofences(pendingIntent());
  }

  static List<Geofence> geofences(List<GeofenceSpec> specs) {
    List<Geofence> geofences = new ArrayList<>();
    for (GeofenceSpec spec : specs) {
      geofences.add(
          new Geofence.Builder()
              .setRequestId(GeofenceIds.inside(spec.destinationId()))
              .setCircularRegion(spec.latitude(), spec.longitude(), spec.radiusMeters())
              .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_DWELL)
              .setLoiteringDelay(DWELL_DELAY_MILLIS)
              .setNotificationResponsiveness(RESPONSIVENESS_MILLIS)
              .setExpirationDuration(Geofence.NEVER_EXPIRE)
              .build());
      geofences.add(
          new Geofence.Builder()
              .setRequestId(GeofenceIds.outside(spec.destinationId()))
              .setCircularRegion(
                  spec.latitude(), spec.longitude(), spec.radiusMeters() + DEPARTURE_HYSTERESIS_METERS)
              .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
              .setNotificationResponsiveness(RESPONSIVENESS_MILLIS)
              .setExpirationDuration(Geofence.NEVER_EXPIRE)
              .build());
    }
    return geofences;
  }

  private boolean hasPermission() {
    return granted(Manifest.permission.ACCESS_FINE_LOCATION)
        && granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
  }

  private boolean granted(String permission) {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
  }

  private PendingIntent pendingIntent() {
    Intent intent = new Intent(context, GeofenceBroadcastReceiver.class);
    // Play Services necesita un PendingIntent mutable para adjuntar los datos de la transición.
    return PendingIntent.getBroadcast(
        context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
  }
}
