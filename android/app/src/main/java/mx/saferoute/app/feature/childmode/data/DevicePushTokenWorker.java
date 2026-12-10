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

/** Registra el token FCM del teléfono del menor (PUT /device/push-token) con reintentos. */
@HiltWorker
public final class DevicePushTokenWorker extends Worker {

  static final String KEY_TOKEN = "token";

  private final ChildModeRepository repository;

  @AssistedInject
  public DevicePushTokenWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters parameters,
      ChildModeRepository repository) {
    super(context, parameters);
    this.repository = repository;
  }

  @NonNull
  @Override
  public Result doWork() {
    String token = getInputData().getString(KEY_TOKEN);
    if (token == null) {
      return Result.failure();
    }
    Outcome<Boolean> outcome = repository.updatePushToken(token);
    if (outcome.isSuccess()) {
      return Result.success();
    }
    return outcome.error() == LoadError.OFFLINE || outcome.error() == LoadError.SERVER
        ? Result.retry()
        : Result.failure();
  }
}
