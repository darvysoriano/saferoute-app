package mx.saferoute.app.core.notifications;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import java.io.IOException;
import mx.saferoute.app.core.network.PushTokenApi;
import retrofit2.Response;

/**
 * Registra o retira el token FCM en el backend (PUT/DELETE /me/push-tokens/{token}, SDD §10.5) con
 * reintentos de WorkManager: sin red o con error transitorio, espera exponencial.
 */
@HiltWorker
public final class PushTokenWorker extends Worker {

  static final String KEY_TOKEN = "token";
  static final String KEY_ACTION = "action";
  static final String ACTION_REGISTER = "register";
  static final String ACTION_UNREGISTER = "unregister";

  private final PushTokenApi api;

  @AssistedInject
  public PushTokenWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters parameters,
      PushTokenApi api) {
    super(context, parameters);
    this.api = api;
  }

  static Data input(String action, String token) {
    return new Data.Builder().putString(KEY_ACTION, action).putString(KEY_TOKEN, token).build();
  }

  @NonNull
  @Override
  public Result doWork() {
    String token = getInputData().getString(KEY_TOKEN);
    String action = getInputData().getString(KEY_ACTION);
    if (token == null || action == null) {
      return Result.failure();
    }
    int status;
    try {
      Response<Void> response =
          ACTION_UNREGISTER.equals(action)
              ? api.unregister(token).execute()
              : api.register(token).execute();
      status = response.code();
    } catch (IOException e) {
      status = 0;
    }
    return switch (PushRetryPolicy.decide(status, getRunAttemptCount())) {
      case SUCCESS -> Result.success();
      case RETRY -> Result.retry();
      case FAILURE -> Result.failure();
    };
  }
}
