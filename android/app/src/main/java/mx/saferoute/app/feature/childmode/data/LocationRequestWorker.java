package mx.saferoute.app.feature.childmode.data;

import android.content.Context;
import android.content.pm.ServiceInfo;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.hilt.work.HiltWorker;
import androidx.work.Data;
import androidx.work.ForegroundInfo;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import mx.saferoute.app.R;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.notifications.NotificationChannels;

/**
 * Responde a LOCATION_REQUEST (RF-044, SDD §9.4): trabajo expedito que toma una lectura y la envía
 * a POST /device/locations. Sin lectura no envía nada (el servidor contará el ciclo como fallido);
 * sin red reintenta hasta {@link #MAX_ATTEMPTS} veces, dentro de los 5 minutos del ciclo.
 */
@HiltWorker
public final class LocationRequestWorker extends Worker {

  public static final String KEY_REQUEST_ID = "locationRequestId";
  static final int MAX_ATTEMPTS = 3;

  private final ChildModeRepository repository;
  private final LocationSource locations;
  private final DeviceSessionStore sessions;

  @AssistedInject
  public LocationRequestWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters parameters,
      ChildModeRepository repository,
      LocationSource locations,
      DeviceSessionStore sessions) {
    super(context, parameters);
    this.repository = repository;
    this.locations = locations;
    this.sessions = sessions;
  }

  public static Data input(String locationRequestId) {
    return new Data.Builder().putString(KEY_REQUEST_ID, locationRequestId).build();
  }

  @NonNull
  @Override
  public Result doWork() {
    if (sessions.session() == null) {
      return Result.failure();
    }
    LocationReading reading = locations.current();
    if (reading == null) {
      return Result.failure();
    }
    Outcome<Boolean> outcome = repository.sendLocation(getInputData().getString(KEY_REQUEST_ID), reading);
    if (outcome.isSuccess()) {
      return Result.success();
    }
    boolean isTransient = outcome.error() == LoadError.OFFLINE || outcome.error() == LoadError.SERVER;
    return isTransient && getRunAttemptCount() + 1 < MAX_ATTEMPTS ? Result.retry() : Result.failure();
  }

  /** Android 11 y anteriores ejecutan el trabajo expedito como servicio en primer plano. */
  @NonNull
  @Override
  public ForegroundInfo getForegroundInfo() {
    var notification =
        new NotificationCompat.Builder(getApplicationContext(), NotificationChannels.CHILD_STATUS)
            .setSmallIcon(R.drawable.ic_place)
            .setContentTitle(getApplicationContext().getString(R.string.child_locating))
            .setSilent(true)
            .build();
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        ? new ForegroundInfo(ChildStatusNotifier.NOTIFICATION_ID + 1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        : new ForegroundInfo(ChildStatusNotifier.NOTIFICATION_ID + 1, notification);
  }
}
