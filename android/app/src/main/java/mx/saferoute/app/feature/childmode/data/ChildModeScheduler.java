package mx.saferoute.app.feature.childmode.data;

import android.content.Context;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import dagger.hilt.android.qualifiers.ApplicationContext;
import java.time.Duration;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Programa el trabajo del modo menor con WorkManager: latido periódico cada 15 minutos (el mínimo
 * de Android, sin despertar el GPS), lectura expedita por cada LOCATION_REQUEST, sincronización de
 * geocercas (RF-027) y envío de la cola de eventos (RF-036).
 */
@Singleton
public class ChildModeScheduler {

  static final String HEARTBEAT_WORK = "child-heartbeat";
  static final String GEOFENCE_SYNC_WORK = "child-geofence-sync";
  static final String EVENTS_WORK = "child-device-events";
  static final Duration HEARTBEAT_INTERVAL = Duration.ofMinutes(15);
  static final Duration RETRY_BACKOFF = Duration.ofSeconds(30);

  private final Context context;

  @Inject
  public ChildModeScheduler(@ApplicationContext Context context) {
    this.context = context;
  }

  private static Constraints network() {
    return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
  }

  /** Inicia (o conserva) el latido periódico. */
  public void startHeartbeat() {
    PeriodicWorkRequest request =
        new PeriodicWorkRequest.Builder(HeartbeatWorker.class, HEARTBEAT_INTERVAL)
            .setConstraints(network())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF)
            .build();
    WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(HEARTBEAT_WORK, ExistingPeriodicWorkPolicy.KEEP, request);
  }

  /** Latido inmediato (tras conceder un permiso, para que el tutor lo vea al momento). */
  public void heartbeatNow() {
    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            HEARTBEAT_WORK + "-now",
            ExistingWorkPolicy.REPLACE,
            new OneTimeWorkRequest.Builder(HeartbeatWorker.class).setConstraints(network()).build());
  }

  /** RF-044: lectura expedita para la solicitud; una por identificador. */
  public void requestLocation(String locationRequestId) {
    OneTimeWorkRequest request =
        new OneTimeWorkRequest.Builder(LocationRequestWorker.class)
            .setInputData(LocationRequestWorker.input(locationRequestId))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setConstraints(network())
            .setBackoffCriteria(BackoffPolicy.LINEAR, RETRY_BACKOFF)
            .build();
    WorkManager.getInstance(context)
        .enqueueUniqueWork("location-" + locationRequestId, ExistingWorkPolicy.KEEP, request);
  }

  /** Token FCM nuevo del teléfono del menor (necesario para RF-044). */
  public void updatePushToken(String token) {
    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            "child-push-token",
            ExistingWorkPolicy.REPLACE,
            new OneTimeWorkRequest.Builder(DevicePushTokenWorker.class)
                .setInputData(new androidx.work.Data.Builder().putString(DevicePushTokenWorker.KEY_TOKEN, token).build())
                .setConstraints(network())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF)
                .build());
  }

  /** RF-027: descarga y registra las geocercas; una sola sincronización a la vez. */
  public void syncGeofences() {
    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            GEOFENCE_SYNC_WORK,
            ExistingWorkPolicy.REPLACE,
            new OneTimeWorkRequest.Builder(GeofenceSyncWorker.class)
                .setConstraints(network())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF)
                .build());
  }

  /** RF-036: envía la cola de eventos en cuanto haya red; las transiciones nuevas se suman. */
  public void flushEvents() {
    WorkManager.getInstance(context)
        .enqueueUniqueWork(
            EVENTS_WORK,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            new OneTimeWorkRequest.Builder(DeviceEventsWorker.class)
                .setConstraints(network())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF)
                .build());
  }

  public void stop() {
    WorkManager.getInstance(context).cancelUniqueWork(HEARTBEAT_WORK);
  }
}
