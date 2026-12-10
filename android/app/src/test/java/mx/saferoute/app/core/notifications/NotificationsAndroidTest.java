package mx.saferoute.app.core.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.app.NotificationManager;
import android.content.Context;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.test.core.app.ApplicationProvider;
import androidx.work.ListenableWorker;
import androidx.work.WorkerFactory;
import androidx.work.WorkerParameters;
import androidx.work.testing.TestWorkerBuilder;
import com.google.firebase.messaging.RemoteMessage;
import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import dagger.hilt.android.testing.HiltTestApplication;
import java.io.IOException;
import java.util.concurrent.Executors;
import mx.saferoute.app.core.network.PushTokenApi;
import okhttp3.MediaType;
import okhttp3.ResponseBody;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import retrofit2.Call;
import retrofit2.Response;

/** Aviso en pantalla, servicio FCM y registro del token con WorkManager (SDD §10). */
@HiltAndroidTest
@RunWith(RobolectricTestRunner.class)
@Config(application = HiltTestApplication.class)
public class NotificationsAndroidTest {

  @Rule public HiltAndroidRule hilt = new HiltAndroidRule(this);

  private final Context context = ApplicationProvider.getApplicationContext();

  @Before
  public void setUp() {
    hilt.inject();
    androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(context);
    NotificationChannels.create(context);
  }

  private static Bundle event(String type) {
    Bundle data = new Bundle();
    data.putString("kind", "SAFETY_EVENT");
    data.putString("type", type);
    data.putString("notificationId", "n-1");
    data.putString("safetyEventId", "e-1");
    data.putString("childId", "c-1");
    data.putString("occurredAt", "2026-11-14T13:42:00Z");
    data.putString("priority", "HIGH");
    return data;
  }

  @Test
  public void servicio_mensajeDeEvento_muestraElAvisoYIgnoraLoDesconocido() {
    SafeRouteMessagingService service = Robolectric.buildService(SafeRouteMessagingService.class).create().get();
    NotificationManager manager = context.getSystemService(NotificationManager.class);

    service.onMessageReceived(new RemoteMessage(event("DEPARTURE")));
    assertEquals(1, shadowOf(manager).size());
    assertEquals("critical", shadowOf(manager).getAllNotifications().get(0).getChannelId());

    Bundle unknown = new Bundle();
    unknown.putString("kind", "OTRO");
    service.onMessageReceived(new RemoteMessage(unknown));
    assertEquals(1, shadowOf(manager).size());

    service.onNewToken("token-1");
  }

  @Test
  public void renderer_notificacionesDesactivadas_noMuestra() {
    NotificationManager manager = context.getSystemService(NotificationManager.class);
    shadowOf(manager).setNotificationsEnabled(false);
    new NotificationRenderer(context, NameDirectory.EMPTY).render(AlertMessage.parse(Bundles.map(event("ARRIVAL"))));
    assertEquals(0, shadowOf(manager).size());
  }

  @Test
  public void registrar_sinFirebase_noFallaYEncolaAlRenovar() {
    PushTokenRegistrar registrar = new PushTokenRegistrar(context);
    assertFalse(registrar.isFirebaseAvailable());
    registrar.onSignedIn();
    registrar.onSignedOut();
    registrar.register("token-2");
  }

  @Test
  public void worker_registraYRetiraSegunLaRespuesta() throws Exception {
    PushTokenApi api = mock(PushTokenApi.class);
    Call<Void> ok = call(204);
    Call<Void> unavailable = call(503);
    Call<Void> offline = failingCall();
    Call<Void> unauthorized = call(401);
    when(api.register("t")).thenReturn(ok);
    when(api.unregister("t")).thenReturn(unavailable);
    assertTrue(run(api, PushTokenWorker.ACTION_REGISTER, "t") instanceof ListenableWorker.Result.Success);
    assertTrue(run(api, PushTokenWorker.ACTION_UNREGISTER, "t") instanceof ListenableWorker.Result.Retry);
    when(api.register("x")).thenReturn(offline);
    assertTrue(run(api, PushTokenWorker.ACTION_REGISTER, "x") instanceof ListenableWorker.Result.Retry);
    when(api.register("y")).thenReturn(unauthorized);
    assertTrue(run(api, PushTokenWorker.ACTION_REGISTER, "y") instanceof ListenableWorker.Result.Failure);
    assertTrue(
        TestWorkerBuilder.from(context, PushTokenWorker.class, Executors.newSingleThreadExecutor())
                .setWorkerFactory(factory(api))
                .build()
                .doWork()
            instanceof ListenableWorker.Result.Failure);
  }

  private ListenableWorker.Result run(PushTokenApi api, String action, String token) {
    return TestWorkerBuilder.from(context, PushTokenWorker.class, Executors.newSingleThreadExecutor())
        .setInputData(PushTokenWorker.input(action, token))
        .setWorkerFactory(factory(api))
        .build()
        .doWork();
  }

  private static WorkerFactory factory(PushTokenApi api) {
    return new WorkerFactory() {
      @Override
      public ListenableWorker createWorker(
          @NonNull Context appContext, @NonNull String className, @NonNull WorkerParameters parameters) {
        return new PushTokenWorker(appContext, parameters, api);
      }
    };
  }

  @SuppressWarnings("unchecked")
  private static Call<Void> call(int code) throws IOException {
    Call<Void> call = mock(Call.class);
    Response<Void> response =
        code < 300
            ? Response.success(code, null)
            : Response.error(code, ResponseBody.create("", MediaType.get("application/json")));
    when(call.execute()).thenReturn(response);
    return call;
  }

  @SuppressWarnings("unchecked")
  private static Call<Void> failingCall() throws IOException {
    Call<Void> call = mock(Call.class);
    when(call.execute()).thenThrow(new IOException("sin red"));
    return call;
  }

  /** Bundle → Map para AlertMessage.parse. */
  private static final class Bundles {
    static java.util.Map<String, String> map(Bundle bundle) {
      java.util.Map<String, String> map = new java.util.HashMap<>();
      for (String key : bundle.keySet()) {
        map.put(key, bundle.getString(key));
      }
      return map;
    }
  }
}
