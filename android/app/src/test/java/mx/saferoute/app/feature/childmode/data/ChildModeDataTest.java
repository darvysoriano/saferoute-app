package mx.saferoute.app.feature.childmode.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import java.time.Instant;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.InMemoryKeyValueStore;
import mx.saferoute.app.testing.TestAppModule;
import org.junit.Rule;
import org.junit.Test;

/** Modo menor: asistente de permisos (RF-017), sesión del dispositivo y repositorio (RF-015, RF-044). */
public class ChildModeDataTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final FakeBackend backend = new FakeBackend();
  private final InMemoryKeyValueStore store = new InMemoryKeyValueStore();
  private final DeviceSessionStore sessions = new DeviceSessionStore(store);
  private final ChildModeRepository repository = new ChildModeRepository(backend.childMode, sessions, TestAppModule.CLOCK);

  private static PermissionSnapshot snapshot(boolean coarse, boolean fine, boolean background, boolean notifications, boolean battery) {
    return new PermissionSnapshot(coarse, fine, background, notifications, battery);
  }

  @Test
  public void guia_ordenSiguientePasoYPermisoDelLatido() {
    PermissionSnapshot none = snapshot(false, false, false, false, false);
    assertEquals(PermissionGuide.Step.PRECISE_LOCATION, PermissionGuide.next(none));
    assertEquals("denied", none.locationPermission());
    assertEquals(0, PermissionGuide.grantedCount(none));

    PermissionSnapshot coarseOnly = snapshot(true, false, false, false, false);
    assertEquals("while_in_use", coarseOnly.locationPermission());
    assertEquals(PermissionGuide.Step.PRECISE_LOCATION, PermissionGuide.next(coarseOnly));

    PermissionSnapshot foreground = snapshot(true, true, false, true, false);
    assertEquals(PermissionGuide.Step.BACKGROUND_LOCATION, PermissionGuide.next(foreground));
    PermissionSnapshot background = snapshot(true, true, true, false, false);
    assertEquals("always", background.locationPermission());
    assertEquals(PermissionGuide.Step.NOTIFICATIONS, PermissionGuide.next(background));
    assertEquals(PermissionGuide.Step.BATTERY_OPTIMIZATION, PermissionGuide.next(snapshot(true, true, true, true, false)));

    PermissionSnapshot all = snapshot(true, true, true, true, true);
    assertTrue(PermissionGuide.isComplete(all));
    assertNull(PermissionGuide.next(all));
    assertEquals(4, PermissionGuide.grantedCount(all));
    assertEquals(4, PermissionGuide.steps(all).size());
  }

  @Test
  public void vincular_conCodigoOQr_guardaLaSesion() {
    assertEquals("K7Q2M9", ChildModeRepository.normalize(" k7q 2m9 "));
    assertEquals("K7Q2M9", ChildModeRepository.normalize("saferoute://pair?code=K7Q2M9&v=1"));
    assertEquals("K7Q2M9", ChildModeRepository.normalize("saferoute://pair?code=k7q2m9"));
    assertFalse(sessions.paired().getValue());

    var outcome = repository.pair("saferoute://pair?code=K7Q2M9", new ChildModeDtos.DeviceInfo());

    assertTrue(outcome.isSuccess());
    DeviceSession session = sessions.session();
    assertEquals("Sofía", session.childName());
    // Ninguna geocerca aplicada hasta que GeofenceSyncWorker las registre (RF-027).
    assertEquals(0, session.configVersion());
    assertEquals("device-access", sessions.currentAccessToken());
    assertTrue(sessions.paired().getValue());
  }

  @Test
  public void vincular_codigoInvalidoSinRedORespuestaIncompleta_falla() {
    assertEquals("DEV-001", repository.pair("AAAAAA", new ChildModeDtos.DeviceInfo()).problemCode());
    backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, repository.pair("K7Q2M9", new ChildModeDtos.DeviceInfo()).error());
    ChildModeRepository broken =
        new ChildModeRepository(
            new DelegatingRemote(backend.childMode) {
              @Override
              public ChildModeDtos.PairResponse pair(ChildModeDtos.PairRequest request) {
                return new ChildModeDtos.PairResponse();
              }
            },
            sessions,
            TestAppModule.CLOCK);
    assertEquals(LoadError.SERVER, broken.pair("K7Q2M9", new ChildModeDtos.DeviceInfo()).error());
    assertNull(sessions.session());
  }

  @Test
  public void latidoUbicacionYToken_usanLaSesion() {
    repository.pair("K7Q2M9", new ChildModeDtos.DeviceInfo());
    PermissionSnapshot permissions = snapshot(true, true, true, true, false);

    assertEquals(Integer.valueOf(4), repository.heartbeat(permissions, 55).value());
    assertEquals("always", backend.lastHeartbeat.locationPermission);
    assertFalse(backend.lastHeartbeat.isBatteryOptimizationExempt);
    assertEquals(0, backend.lastHeartbeat.appliedConfigVersion);
    // El latido no marca la versión como aplicada: solo la sincronización de geocercas.
    assertEquals(0, sessions.configVersion());
    assertEquals(TestAppModule.CLOCK.instant(), sessions.lastHeartbeat());

    LocationReading reading = new LocationReading(19.37, -99.17, 12, Instant.parse("2026-11-14T18:00:00Z"), false);
    assertTrue(repository.sendLocation("req-1", reading).value());
    assertTrue(repository.sendLocation(null, reading).value());
    assertEquals(java.util.List.of("req-1", "spontaneous"), backend.sentLocations);
    assertTrue(repository.updatePushToken("fcm-1").value());
    assertTrue(backend.calls.contains("devicePushToken:fcm-1"));

    backend.failure = FakeBackend.http(401, "AUT-001");
    assertEquals(LoadError.UNAUTHORIZED, repository.heartbeat(permissions, null).error());
    assertFalse(repository.sendLocation("req-2", reading).isSuccess());
    assertFalse(repository.updatePushToken("fcm-2").isSuccess());
  }

  @Test
  public void sesion_tokensVersionYBorradoSoloDelModoMenor() {
    store.values.put("access_token", "del-tutor");
    sessions.save(new DeviceSession("d", "c", "Sofía", "a", "r", 2));
    sessions.updateTokens("a2", Instant.EPOCH, "r2");
    assertEquals("r2", sessions.refreshToken());
    store.values.put(DeviceSessionStore.CONFIG_VERSION, "x");
    assertEquals(0, sessions.configVersion());
    store.values.put(DeviceSessionStore.LAST_HEARTBEAT, "ayer");
    assertNull(sessions.lastHeartbeat());

    sessions.clear();

    assertNull(sessions.session());
    assertFalse(sessions.paired().getValue());
    assertEquals("del-tutor", store.values.get("access_token"));
    sessions.clear();
  }

  /** Remoto que delega salvo los métodos sobrescritos. */
  private static class DelegatingRemote implements ChildModeRemote {
    private final ChildModeRemote delegate;

    DelegatingRemote(ChildModeRemote delegate) {
      this.delegate = delegate;
    }

    @Override
    public ChildModeDtos.PairResponse pair(ChildModeDtos.PairRequest request) throws IOException {
      return delegate.pair(request);
    }

    @Override
    public ChildModeDtos.TokensDto refresh(String refreshToken) throws IOException {
      return delegate.refresh(refreshToken);
    }

    @Override
    public ChildModeDtos.HeartbeatResponse heartbeat(ChildModeDtos.HeartbeatRequest request) throws IOException {
      return delegate.heartbeat(request);
    }

    @Override
    public void location(ChildModeDtos.LocationRequest request) throws IOException {
      delegate.location(request);
    }

    @Override
    public ChildModeDtos.GeofencesDto geofences() throws IOException {
      return delegate.geofences();
    }

    @Override
    public ChildModeDtos.EventsResponse events(ChildModeDtos.EventsRequest request) throws IOException {
      return delegate.events(request);
    }

    @Override
    public void pushToken(String token) throws IOException {
      delegate.pushToken(token);
    }
  }
}
