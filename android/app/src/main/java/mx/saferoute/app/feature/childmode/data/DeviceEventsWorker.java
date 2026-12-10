package mx.saferoute.app.feature.childmode.data;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import java.util.List;
import mx.saferoute.app.core.data.DeviceEventEntity;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;

/**
 * Vacía la cola offline (RF-036) en lotes de hasta 100 con POST /device/events. Borra lo que el
 * servidor procesó (aceptado, repetido o rechazado) y reintenta con espera exponencial si no hay
 * red; el {@code eventId} hace idempotente el reenvío.
 */
@HiltWorker
public final class DeviceEventsWorker extends Worker {

  /** Tope de lotes por ejecución para no retener el worker si la cola crece mientras corre. */
  static final int MAX_BATCHES = 10;

  private final ChildModeRepository repository;
  private final DeviceEventQueue queue;
  private final DeviceSessionStore sessions;

  @AssistedInject
  public DeviceEventsWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters parameters,
      ChildModeRepository repository,
      DeviceEventQueue queue,
      DeviceSessionStore sessions) {
    super(context, parameters);
    this.repository = repository;
    this.queue = queue;
    this.sessions = sessions;
  }

  @NonNull
  @Override
  public Result doWork() {
    if (sessions.session() == null) {
      queue.clear();
      return Result.success();
    }
    for (int i = 0; i < MAX_BATCHES; i++) {
      List<DeviceEventEntity> batch = queue.nextBatch();
      if (batch.isEmpty()) {
        return Result.success();
      }
      Outcome<List<String>> outcome = repository.sendEvents(batch);
      if (outcome.value() == null) {
        if (outcome.error() == LoadError.UNAUTHORIZED) {
          queue.clear(); // Desvinculado: los eventos ya no tienen a quién pertenecer.
          return Result.failure();
        }
        return Result.retry();
      }
      if (outcome.value().isEmpty()) {
        return Result.retry(); // Respuesta sin identificadores: no se borra nada.
      }
      queue.remove(outcome.value());
    }
    return queue.size() == 0 ? Result.success() : Result.retry();
  }
}
