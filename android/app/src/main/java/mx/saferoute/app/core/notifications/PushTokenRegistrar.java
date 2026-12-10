package mx.saferoute.app.core.notifications;

import android.content.Context;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import mx.saferoute.app.core.account.PushRegistration;
import dagger.hilt.android.qualifiers.ApplicationContext;
import java.time.Duration;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Ciclo de vida del token FCM del tutor (SDD §10.5): registro al iniciar sesión y al arrancar,
 * renovación en onNewToken, retiro al cerrar sesión. Los avisos de eventos van solo por token, para
 * que un tutor revocado deje de recibirlos de inmediato (RF-012); el único topic es
 * "announcements", con avisos del sistema sin datos de menores.
 */
@Singleton
public final class PushTokenRegistrar implements PushRegistration {

  public static final String ANNOUNCEMENTS_TOPIC = "announcements";
  static final Duration INITIAL_BACKOFF = Duration.ofSeconds(30);
  private static final String UNIQUE_WORK = "push-token";

  private final Context context;

  @Inject
  public PushTokenRegistrar(@ApplicationContext Context context) {
    this.context = context;
  }

  @Override
  public void onSignedIn() {
    registerCurrentToken();
  }

  @Override
  public void onSignedOut() {
    unregisterCurrentToken();
  }

  /**
   * Sin google-services.json (ambiente local sin FCM) Firebase no se inicializa: no hay token que
   * registrar y llamar a FirebaseMessaging fallaría.
   */
  boolean isFirebaseAvailable() {
    return !FirebaseApp.getApps(context).isEmpty();
  }

  /** Al iniciar sesión y al arrancar con sesión: pide el token actual y lo registra. */
  public void registerCurrentToken() {
    if (!isFirebaseAvailable()) {
      return;
    }
    FirebaseMessaging.getInstance()
        .getToken()
        .addOnSuccessListener(this::register);
    FirebaseMessaging.getInstance().subscribeToTopic(ANNOUNCEMENTS_TOPIC);
  }

  /** onNewToken: Firebase rotó el token. */
  public void register(String token) {
    enqueue(PushTokenWorker.ACTION_REGISTER, token);
  }

  /** Al cerrar sesión: el teléfono deja de recibir avisos de ese tutor. */
  public void unregisterCurrentToken() {
    if (!isFirebaseAvailable()) {
      return;
    }
    FirebaseMessaging.getInstance()
        .getToken()
        .addOnSuccessListener(token -> enqueue(PushTokenWorker.ACTION_UNREGISTER, token));
  }

  private void enqueue(String action, String token) {
    OneTimeWorkRequest request =
        new OneTimeWorkRequest.Builder(PushTokenWorker.class)
            .setInputData(PushTokenWorker.input(action, token))
            .setConstraints(
                new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, INITIAL_BACKOFF)
            .build();
    // REPLACE: solo cuenta la última operación (un registro tras un retiro lo anula y viceversa).
    WorkManager.getInstance(context)
        .enqueueUniqueWork(UNIQUE_WORK, ExistingWorkPolicy.REPLACE, request);
  }
}
