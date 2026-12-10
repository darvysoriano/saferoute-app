package mx.saferoute.app.feature.childmode.data;

import android.content.Context;
import android.location.Location;
import android.os.Build;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.Tasks;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.jspecify.annotations.Nullable;

/**
 * Una sola lectura de alta precisión cuando el servidor la pide (SDD §9.4): acepta una lectura del
 * sistema de hasta 60 s y espera como máximo 25 s. El GPS no queda encendido entre solicitudes: son
 * a lo sumo 3 lecturas por hora y solo dentro de ventanas de vigilancia (batería, RNF-PER-03).
 */
public final class FusedLocationSource implements LocationSource {

  static final long MAX_AGE_MS = 60_000;
  static final long DURATION_MS = 25_000;

  private final Context context;

  public FusedLocationSource(Context context) {
    this.context = context;
  }

  @Override
  public @Nullable LocationReading current() {
    CancellationTokenSource cancellation = new CancellationTokenSource();
    CurrentLocationRequest request =
        new CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_AGE_MS)
            .setDurationMillis(DURATION_MS)
            .build();
    try {
      Location location =
          Tasks.await(
              LocationServices.getFusedLocationProviderClient(context)
                  .getCurrentLocation(request, cancellation.getToken()),
              DURATION_MS + 5_000,
              TimeUnit.MILLISECONDS);
      return location == null ? null : toReading(location);
    } catch (SecurityException | ExecutionException | TimeoutException e) {
      cancellation.cancel();
      return null;
    } catch (InterruptedException e) {
      cancellation.cancel();
      Thread.currentThread().interrupt();
      return null;
    }
  }

  static LocationReading toReading(Location location) {
    boolean isMock =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? location.isMock() : location.isFromMockProvider();
    return new LocationReading(
        location.getLatitude(),
        location.getLongitude(),
        location.hasAccuracy() ? location.getAccuracy() : 9999,
        Instant.ofEpochMilli(location.getTime()),
        isMock);
  }
}
