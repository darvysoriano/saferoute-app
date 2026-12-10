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
 * Latido del modo menor cada 15 minutos (SDD §7.8): permisos, batería y versión de geocercas.
 * Alimenta las alertas de permiso retirado (RF-040), sin conexión (RF-041) y batería baja (RF-042)
 * y vuelve a publicar el aviso permanente (RF-018). Sin red, WorkManager lo reintenta con espera
 * exponencial; si el dispositivo fue desvinculado, deja de ejecutarse. Si el servidor tiene una
 * versión de geocercas más nueva que la aplicada, programa su sincronización (RF-027).
 */
@HiltWorker
public final class HeartbeatWorker extends Worker {

  private final ChildModeRepository repository;
  private final PermissionChecker permissions;
  private final DeviceSessionStore sessions;
  private final ChildModeScheduler scheduler;

  @AssistedInject
  public HeartbeatWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters parameters,
      ChildModeRepository repository,
      PermissionChecker permissions,
      DeviceSessionStore sessions,
      ChildModeScheduler scheduler) {
    super(context, parameters);
    this.repository = repository;
    this.permissions = permissions;
    this.sessions = sessions;
    this.scheduler = scheduler;
  }

  @NonNull
  @Override
  public Result doWork() {
    DeviceSession session = sessions.session();
    if (session == null) {
      ChildStatusNotifier.hide(getApplicationContext());
      return Result.success();
    }
    ChildStatusNotifier.show(getApplicationContext(), session.childName());
    Outcome<Integer> outcome = repository.heartbeat(permissions.snapshot(), permissions.batteryLevel());
    if (outcome.value() != null) {
      if (outcome.value() > sessions.configVersion()) {
        scheduler.syncGeofences(); // RF-027: el tutor cambió destinos u horarios.
      }
      return Result.success();
    }
    if (outcome.error() == LoadError.UNAUTHORIZED) {
      ChildStatusNotifier.hide(getApplicationContext());
      return Result.failure();
    }
    return Result.retry();
  }
}
