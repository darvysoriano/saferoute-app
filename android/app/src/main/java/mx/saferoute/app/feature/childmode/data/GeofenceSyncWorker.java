package mx.saferoute.app.feature.childmode.data;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;

/**
 * Descarga las geocercas vigentes (GET /device/geofences, RF-027) y las registra en el sistema.
 * Solo si quedaron registradas guarda la versión, que el siguiente latido reporta como aplicada;
 * así el tutor ve «pendiente» mientras falte el permiso. Sin sesión, quita las geocercas.
 */
@HiltWorker
public final class GeofenceSyncWorker extends Worker {

  private final ChildModeRepository repository;
  private final GeofenceRegistrar registrar;
  private final DeviceSessionStore sessions;
  private final ChildModeScheduler scheduler;

  @AssistedInject
  public GeofenceSyncWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters parameters,
      ChildModeRepository repository,
      GeofenceRegistrar registrar,
      DeviceSessionStore sessions,
      ChildModeScheduler scheduler) {
    super(context, parameters);
    this.repository = repository;
    this.registrar = registrar;
    this.sessions = sessions;
    this.scheduler = scheduler;
  }

  @NonNull
  @Override
  public Result doWork() {
    if (sessions.session() == null) {
      registrar.clear();
      return Result.success();
    }
    Outcome<GeofenceConfig> outcome = repository.geofences();
    GeofenceConfig config = outcome.value();
    if (config == null) {
      if (outcome.error() == LoadError.UNAUTHORIZED) {
        registrar.clear();
        return Result.failure();
      }
      return Result.retry();
    }
    if (!registrar.replaceAll(config.geofences())) {
      // Sin permiso: se reintenta cuando el menor lo conceda (el asistente pide otro latido).
      return Result.success();
    }
    sessions.updateConfigVersion(config.version());
    scheduler.heartbeatNow();
    return Result.success();
  }
}
