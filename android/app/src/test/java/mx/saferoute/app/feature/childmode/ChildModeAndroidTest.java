package mx.saferoute.app.feature.childmode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.app.NotificationManager;
import android.content.Context;
import android.location.Location;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.test.core.app.ApplicationProvider;
import androidx.work.ListenableWorker;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.WorkerFactory;
import androidx.work.WorkerParameters;
import androidx.work.testing.TestWorkerBuilder;
import androidx.work.testing.WorkManagerTestInitHelper;
import com.google.firebase.messaging.RemoteMessage;
import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import dagger.hilt.android.testing.HiltTestApplication;
import java.util.List;
import java.util.concurrent.Executors;
import javax.inject.Inject;
import mx.saferoute.app.core.notifications.NotificationChannels;
import mx.saferoute.app.core.notifications.SafeRouteMessagingService;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos;
import mx.saferoute.app.feature.childmode.data.ChildModeRepository;
import mx.saferoute.app.feature.childmode.data.ChildModeScheduler;
import mx.saferoute.app.feature.childmode.data.ChildStatusNotifier;
import mx.saferoute.app.feature.childmode.data.DevicePushTokenWorker;
import mx.saferoute.app.feature.childmode.data.DeviceSessionStore;
import mx.saferoute.app.feature.childmode.data.HeartbeatWorker;
import mx.saferoute.app.feature.childmode.data.BootReceiver;
import mx.saferoute.app.feature.childmode.data.DeviceEventQueue;
import mx.saferoute.app.feature.childmode.data.DeviceEventsWorker;
import mx.saferoute.app.feature.childmode.data.GeofenceSyncWorker;
import mx.saferoute.app.feature.childmode.data.LocationReading;
import mx.saferoute.app.feature.childmode.data.LocationRequestWorker;
import mx.saferoute.app.feature.childmode.data.PermissionChecker;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestAppModule;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Trabajo en segundo plano del modo menor con Android (Robolectric + Hilt): RF-017, RF-018, RF-044. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner.class)
@Config(application = HiltTestApplication.class)
public class ChildModeAndroidTest {

  @Rule public HiltAndroidRule hilt = new HiltAndroidRule(this);

  @Inject ChildModeRepository repository;
  @Inject DeviceSessionStore sessions;
  @Inject PermissionChecker permissions;
  @Inject ChildModeScheduler scheduler;
  @Inject DeviceEventQueue queue;

  private final Context context = ApplicationProvider.getApplicationContext();
  private FakeBackend backend;

  @Before
  public void setUp() {
    backend = new FakeBackend();
    TestAppModule.backend = backend;
    hilt.inject();
    WorkManagerTestInitHelper.initializeTestWorkManager(context);
    NotificationChannels.create(context);
  }

  private void pair() {
    repository.pair("K7Q2M9", new ChildModeDtos.DeviceInfo());
  }

  private WorkerFactory factory() {
    return new WorkerFactory() {
      @Override
      public ListenableWorker createWorker(
          @NonNull Context appContext, @NonNull String className, @NonNull WorkerParameters parameters) {
        if (className.equals(HeartbeatWorker.class.getName())) {
          return new HeartbeatWorker(appContext, parameters, repository, permissions, sessions, scheduler);
        }
        if (className.equals(GeofenceSyncWorker.class.getName())) {
          return new GeofenceSyncWorker(appContext, parameters, repository, backend.geofences, sessions, scheduler);
        }
        if (className.equals(DeviceEventsWorker.class.getName())) {
          return new DeviceEventsWorker(appContext, parameters, repository, queue, sessions);
        }
        if (className.equals(LocationRequestWorker.class.getName())) {
          return new LocationRequestWorker(appContext, parameters, repository, () -> backend.location, sessions);
        }
        return new DevicePushTokenWorker(appContext, parameters, repository);
      }
    };
  }

  private <W extends androidx.work.Worker> ListenableWorker.Result run(Class<W> type, androidx.work.Data input) {
    return TestWorkerBuilder.from(context, type, Executors.newSingleThreadExecutor())
        .setWorkerFactory(factory())
        .setInputData(input)
        .build()
        .doWork();
  }

  @Test
  public void permisos_reflejanLoConcedido() {
    assertEquals("denied", permissions.snapshot().locationPermission());
    shadowOf((Application) context)
        .grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS);
    var snapshot = permissions.snapshot();
    assertEquals("always", snapshot.locationPermission());
    assertTrue(snapshot.hasNotifications());
    permissions.batteryLevel();
  }

  @Test
  public void latido_conSesionPublicaElAvisoYEnviaElEstado() {
    assertTrue(run(HeartbeatWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertFalse(backend.calls.contains("heartbeat"));

    pair();
    assertTrue(run(HeartbeatWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertNotNull(backend.lastHeartbeat);
    NotificationManager manager = context.getSystemService(NotificationManager.class);
    assertNotNull(shadowOf(manager).getNotification(ChildStatusNotifier.NOTIFICATION_ID));
    assertTrue((shadowOf(manager).getNotification(ChildStatusNotifier.NOTIFICATION_ID).flags & android.app.Notification.FLAG_ONGOING_EVENT) != 0);

    backend.failure = new java.io.IOException("sin red");
    assertTrue(run(HeartbeatWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Retry);
    backend.failure = FakeBackend.http(401, "AUT-001");
    assertTrue(run(HeartbeatWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Failure);
  }

  @Test
  public void solicitudDeUbicacion_enviaLaLecturaConSuIdentificador() {
    assertTrue(run(LocationRequestWorker.class, LocationRequestWorker.input("req-0")) instanceof ListenableWorker.Result.Failure);
    pair();
    assertTrue(run(LocationRequestWorker.class, LocationRequestWorker.input("req-1")) instanceof ListenableWorker.Result.Success);
    assertEquals(List.of("req-1"), backend.sentLocations);

    backend.failure = new java.io.IOException("sin red");
    assertTrue(run(LocationRequestWorker.class, LocationRequestWorker.input("req-2")) instanceof ListenableWorker.Result.Retry);
    backend.failure = FakeBackend.http(400, "VAL-001");
    assertTrue(run(LocationRequestWorker.class, LocationRequestWorker.input("req-3")) instanceof ListenableWorker.Result.Failure);
    backend.failure = null;
    backend.location = null;
    assertTrue(run(LocationRequestWorker.class, LocationRequestWorker.input("req-4")) instanceof ListenableWorker.Result.Failure);
  }

  @Test
  public void tokenFcm_seRegistraConReintentos() {
    pair();
    assertTrue(run(DevicePushTokenWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Failure);
    androidx.work.Data token = new androidx.work.Data.Builder().putString("token", "fcm-9").build();
    assertTrue(run(DevicePushTokenWorker.class, token) instanceof ListenableWorker.Result.Success);
    backend.failure = new java.io.IOException("sin red");
    assertTrue(run(DevicePushTokenWorker.class, token) instanceof ListenableWorker.Result.Retry);
    backend.failure = FakeBackend.http(422, "NTF-001");
    assertTrue(run(DevicePushTokenWorker.class, token) instanceof ListenableWorker.Result.Failure);
  }

  @Test
  public void programador_encolaLatidoUbicacionYToken() throws Exception {
    scheduler.startHeartbeat();
    scheduler.heartbeatNow();
    scheduler.requestLocation("req-5");
    scheduler.updatePushToken("fcm-5");
    WorkManager work = WorkManager.getInstance(context);
    assertFalse(work.getWorkInfosForUniqueWork("child-heartbeat").get().isEmpty());
    assertFalse(work.getWorkInfosForUniqueWork("location-req-5").get().isEmpty());
    scheduler.stop();
    assertEquals(WorkInfo.State.CANCELLED, work.getWorkInfosForUniqueWork("child-heartbeat").get().get(0).getState());
  }

  @Test
  public void mensajeLocationRequest_encolaLaLecturaSoloSiEstaVinculado() throws Exception {
    SafeRouteMessagingService service = Robolectric.buildService(SafeRouteMessagingService.class).create().get();
    Bundle data = new Bundle();
    data.putString("kind", "LOCATION_REQUEST");
    data.putString("locationRequestId", "req-6");
    service.onMessageReceived(new RemoteMessage(data));
    WorkManager work = WorkManager.getInstance(context);
    assertTrue(work.getWorkInfosForUniqueWork("location-req-6").get().isEmpty());

    pair();
    service.onMessageReceived(new RemoteMessage(data));
    service.onNewToken("fcm-7");
    assertFalse(work.getWorkInfosForUniqueWork("location-req-6").get().isEmpty());
    assertFalse(work.getWorkInfosForUniqueWork("child-push-token").get().isEmpty());
  }

  @Test
  public void avisoPermanente_seOcultaYLaLecturaDelSistemaSeConvierte() {
    ChildStatusNotifier.show(context, "Sofía");
    NotificationManager manager = context.getSystemService(NotificationManager.class);
    assertNotNull(shadowOf(manager).getNotification(ChildStatusNotifier.NOTIFICATION_ID));
    ChildStatusNotifier.hide(context);
    assertNull(shadowOf(manager).getNotification(ChildStatusNotifier.NOTIFICATION_ID));

    Location location = new Location("fused");
    location.setLatitude(19.37);
    location.setLongitude(-99.17);
    location.setAccuracy(15f);
    location.setTime(1_000L);
    var reading = mx.saferoute.app.feature.childmode.data.FusedLocationSourceAccess.toReading(location);
    assertEquals(15.0, reading.accuracyMeters(), 0.01);
    assertEquals(1_000L, reading.capturedAt().toEpochMilli());
  }

  // ------------------------------------------------- geocercas y cola de eventos (RF-027, RF-036)

  @Test
  public void geocercas_seRegistranYSoloEntoncesSeReportanAplicadas() {
    assertTrue(run(GeofenceSyncWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertTrue(backend.calls.contains("clearGeofences")); // Sin sesión: se quitan.

    pair();
    assertEquals(0, sessions.configVersion());
    backend.isGeofencePermissionGranted = false;
    assertTrue(run(GeofenceSyncWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertEquals(0, sessions.configVersion());

    backend.isGeofencePermissionGranted = true;
    assertTrue(run(GeofenceSyncWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertEquals(4, sessions.configVersion());
    assertEquals(FakeBackend.DESTINATION, backend.registeredGeofences.get(0).destinationId());

    backend.failure = new java.io.IOException("sin red");
    assertTrue(run(GeofenceSyncWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Retry);
    backend.failure = FakeBackend.http(401, "AUT-001");
    assertTrue(run(GeofenceSyncWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Failure);
    assertTrue(backend.registeredGeofences.isEmpty());
  }

  @Test
  public void latido_conVersionNueva_programaLaSincronizacion() throws Exception {
    pair();
    assertTrue(run(HeartbeatWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertEquals(0, backend.lastHeartbeat.appliedConfigVersion);
    WorkManager work = WorkManager.getInstance(context);
    assertFalse(work.getWorkInfosForUniqueWork("child-geofence-sync").get().isEmpty());
  }

  @Test
  public void colaDeEventos_seEnviaYSeVaciaSinDuplicar() {
    queue.enqueue(DeviceEventQueue.GEOFENCE_DWELL, FakeBackend.DESTINATION, java.time.Instant.EPOCH, null, null);
    assertTrue(run(DeviceEventsWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertEquals(0, queue.size()); // Sin sesión la cola no tiene a quién pertenecer.

    pair();
    LocationReading fix = new LocationReading(19.371234, -99.178456, 12, java.time.Instant.parse("2026-11-14T13:40:00Z"), false);
    queue.enqueue(DeviceEventQueue.GEOFENCE_DWELL, FakeBackend.DESTINATION, fix.capturedAt(), fix, 80);
    queue.enqueue(DeviceEventQueue.GEOFENCE_EXIT, FakeBackend.DESTINATION, fix.capturedAt().plusSeconds(3600), fix, 78);
    backend.failure = new java.io.IOException("sin red");
    assertTrue(run(DeviceEventsWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Retry);
    assertEquals(2, queue.size());

    backend.failure = null;
    assertTrue(run(DeviceEventsWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Success);
    assertEquals(0, queue.size());
    assertEquals(2, backend.sentEvents.size());
    assertEquals("GEOFENCE_DWELL", backend.sentEvents.get(0).type);
    assertEquals(Integer.valueOf(80), backend.sentEvents.get(0).batteryLevel);

    queue.enqueue(DeviceEventQueue.GEOFENCE_EXIT, FakeBackend.DESTINATION, fix.capturedAt(), fix, null);
    backend.failure = FakeBackend.http(401, "AUT-001");
    assertTrue(run(DeviceEventsWorker.class, androidx.work.Data.EMPTY) instanceof ListenableWorker.Result.Failure);
    assertEquals(0, queue.size());
  }

  @Test
  public void reinicio_reprogramaLatidoGeocercasYCola() throws Exception {
    BootReceiver receiver = new BootReceiver();
    WorkManager work = WorkManager.getInstance(context);
    receiver.onReceive(context, new android.content.Intent(android.content.Intent.ACTION_BOOT_COMPLETED));
    assertTrue(work.getWorkInfosForUniqueWork("child-geofence-sync").get().isEmpty());

    pair();
    receiver.onReceive(context, new android.content.Intent("otra.accion"));
    assertTrue(work.getWorkInfosForUniqueWork("child-geofence-sync").get().isEmpty());
    receiver.onReceive(context, new android.content.Intent(android.content.Intent.ACTION_MY_PACKAGE_REPLACED));
    assertFalse(work.getWorkInfosForUniqueWork("child-geofence-sync").get().isEmpty());
    assertFalse(work.getWorkInfosForUniqueWork("child-device-events").get().isEmpty());
    assertFalse(work.getWorkInfosForUniqueWork("child-heartbeat").get().isEmpty());
  }
}
