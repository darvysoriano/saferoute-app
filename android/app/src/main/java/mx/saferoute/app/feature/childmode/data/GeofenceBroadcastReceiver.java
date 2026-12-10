package mx.saferoute.app.feature.childmode.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Build;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingEvent;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.Clock;
import java.time.Instant;
import javax.inject.Inject;
import mx.saferoute.app.core.data.AppExecutors;
import org.jspecify.annotations.Nullable;

/**
 * Transiciones de geocerca (RF-030, RF-032): DWELL en {@code dst:{id}:in} es una llegada y EXIT en
 * {@code dst:{id}:out} una posible salida. Cada una se encola con la posición que la disparó y se
 * envía con {@link DeviceEventsWorker}; el servidor decide con sus reglas (precisión, ventana,
 * histéresis). Si el sistema deja de dar geocercas (ubicación apagada) se reporta
 * GEOFENCE_NOT_AVAILABLE.
 */
@AndroidEntryPoint
public class GeofenceBroadcastReceiver extends BroadcastReceiver {

  @Inject DeviceEventQueue queue;
  @Inject ChildModeScheduler scheduler;
  @Inject PermissionChecker permissions;
  @Inject DeviceSessionStore sessions;
  @Inject AppExecutors executors;
  @Inject Clock clock;

  @Override
  public void onReceive(Context context, Intent intent) {
    GeofencingEvent event = GeofencingEvent.fromIntent(intent);
    if (event == null || sessions.session() == null) {
      return;
    }
    PendingResult pending = goAsync();
    executors.io().execute(() -> {
      try {
        if (handle(event)) {
          scheduler.flushEvents();
        }
      } finally {
        pending.finish();
      }
    });
  }

  /** Encola los eventos de la transición; devuelve verdadero si encoló alguno. */
  boolean handle(GeofencingEvent event) {
    Integer battery = permissions.batteryLevel();
    if (event.hasError()) {
      if (event.getErrorCode() == GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE) {
        queue.enqueue(DeviceEventQueue.GEOFENCE_NOT_AVAILABLE, null, clock.instant(), null, battery);
        return true;
      }
      return false;
    }
    String type =
        switch (event.getGeofenceTransition()) {
          case Geofence.GEOFENCE_TRANSITION_DWELL -> DeviceEventQueue.GEOFENCE_DWELL;
          case Geofence.GEOFENCE_TRANSITION_EXIT -> DeviceEventQueue.GEOFENCE_EXIT;
          default -> null;
        };
    if (type == null || event.getTriggeringGeofences() == null) {
      return false;
    }
    LocationReading fix = reading(event.getTriggeringLocation());
    Instant occurredAt = fix == null ? clock.instant() : fix.capturedAt();
    boolean isQueued = false;
    for (Geofence geofence : event.getTriggeringGeofences()) {
      String destinationId = GeofenceIds.destinationOf(geofence.getRequestId());
      if (destinationId != null) {
        queue.enqueue(type, destinationId, occurredAt, fix, battery);
        isQueued = true;
      }
    }
    return isQueued;
  }

  static @Nullable LocationReading reading(@Nullable Location location) {
    if (location == null) {
      return null;
    }
    boolean isMock =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? location.isMock() : location.isFromMockProvider();
    return new LocationReading(
        location.getLatitude(),
        location.getLongitude(),
        location.getAccuracy(),
        Instant.ofEpochMilli(location.getTime()),
        isMock);
  }
}
