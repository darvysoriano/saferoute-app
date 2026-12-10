package mx.saferoute.app.feature.childmode.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mx.saferoute.app.core.network.AuthInterceptor;
import mx.saferoute.app.core.network.RetryInterceptor;
import mx.saferoute.app.core.network.TokenAuthenticator;
import mx.saferoute.app.testing.InMemoryKeyValueStore;
import mx.saferoute.app.testing.TestAppModule;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import retrofit2.Retrofit;
import retrofit2.converter.moshi.MoshiConverterFactory;

/**
 * Contrato HTTP del modo menor, renovación del token del dispositivo ante un 401 y reintento de
 * peticiones idempotentes (Retry Pattern).
 */
public class ChildModeHttpTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final MockWebServer server = new MockWebServer();
  private final DeviceSessionStore session = new DeviceSessionStore(new InMemoryKeyValueStore());
  private ChildModeRemote remote;

  @Before
  public void setUp() throws IOException {
    server.start();
    session.save(new DeviceSession("d", "c", "Sofía", "device-access", "device-refresh", 1));
    OkHttpClient anonymous = new OkHttpClient.Builder().addInterceptor(new RetryInterceptor()).build();
    ChildModeApi plain = retrofit(anonymous).create(ChildModeApi.class);
    OkHttpClient device =
        anonymous.newBuilder()
            .addInterceptor(new AuthInterceptor(session))
            .authenticator(new TokenAuthenticator(session, new DeviceTokenRefresher(plain, TestAppModule.CLOCK)))
            .build();
    remote = ChildModeRemote.of(plain, retrofit(device).create(ChildModeApi.class));
  }

  @After
  public void tearDown() {
    server.close();
  }

  private Retrofit retrofit(OkHttpClient client) {
    return new Retrofit.Builder()
        .baseUrl(server.url("/api/v1/"))
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create())
        .build();
  }

  private void enqueue(int code, String body) {
    server.enqueue(new MockResponse.Builder().code(code).body(body).addHeader("Content-Type", "application/json").build());
  }

  private String json(String raw) {
    return raw.replace('\'', '"');
  }

  @Test
  public void endpointsDelDispositivo_rutasYCuerpos() throws Exception {
    enqueue(200, json("{'deviceId':'d','child':{'childId':'c','displayName':'Sofía'},'tokens':{'accessToken':'a','refreshToken':'r'},'geofenceConfigVersion':2}"));
    ChildModeDtos.PairRequest pair = new ChildModeDtos.PairRequest();
    pair.pairingCode = "K7Q2M9";
    assertEquals("d", remote.pair(pair).deviceId);
    var recorded = server.takeRequest(5, TimeUnit.SECONDS);
    assertEquals("/api/v1/device/pair", recorded.getTarget());
    assertNull(recorded.getHeaders().get("Authorization"));

    enqueue(200, json("{'configVersion':5}"));
    assertEquals(5, remote.heartbeat(new ChildModeDtos.HeartbeatRequest()).configVersion);
    assertEquals("Bearer device-access", server.takeRequest(5, TimeUnit.SECONDS).getHeaders().get("Authorization"));

    enqueue(202, "");
    ChildModeDtos.LocationRequest location = new ChildModeDtos.LocationRequest();
    location.locationRequestId = "req-1";
    remote.location(location);
    assertTrue(server.takeRequest(5, TimeUnit.SECONDS).getBody().utf8().contains(json("'locationRequestId':'req-1'")));

    enqueue(200, json("{'configVersion':4,'geofences':[{'destinationId':'d-1','name':'Escuela','latitude':19.37,'longitude':-99.17,'radiusMeters':150,'schedules':[]}]}"));
    ChildModeDtos.GeofencesDto geofences = remote.geofences();
    assertEquals(4, geofences.configVersion);
    assertEquals(150, geofences.geofences.get(0).radiusMeters);
    assertEquals("/api/v1/device/geofences", server.takeRequest(5, TimeUnit.SECONDS).getTarget());

    enqueue(202, json("{'accepted':['e-1'],'duplicates':[],'rejected':[{'eventId':'e-2','code':'VAL-001'}]}"));
    ChildModeDtos.EventDto event = new ChildModeDtos.EventDto();
    event.eventId = "e-1";
    event.type = "GEOFENCE_DWELL";
    event.destinationId = "d-1";
    event.occurredAt = "2026-11-14T13:40:00Z";
    ChildModeDtos.EventsRequest events = new ChildModeDtos.EventsRequest();
    events.events = java.util.List.of(event);
    ChildModeDtos.EventsResponse response = remote.events(events);
    assertEquals(java.util.List.of("e-1"), response.accepted);
    assertEquals("VAL-001", response.rejected.get(0).code);
    var sent = server.takeRequest(5, TimeUnit.SECONDS);
    assertEquals("/api/v1/device/events", sent.getTarget());
    assertTrue(sent.getBody().utf8().contains(json("'type':'GEOFENCE_DWELL'")));

    enqueue(204, "");
    remote.pushToken("fcm-1");
    var push = server.takeRequest(5, TimeUnit.SECONDS);
    assertEquals("PUT", push.getMethod());
    assertEquals("/api/v1/device/push-token/fcm-1", push.getTarget());

    enqueue(200, json("{'accessToken':'a2','accessTokenExpiresAt':'2026-11-14T12:00:00Z','refreshToken':'r2'}"));
    assertEquals("a2", remote.refresh("r").accessToken);
  }

  @Test
  public void tokenDelDispositivoVencido_seRenuevaConDeviceTokenRefresh() throws Exception {
    enqueue(401, "");
    enqueue(200, json("{'accessToken':'device-access-2','accessTokenExpiresAt':'mal','refreshToken':'device-refresh-2'}"));
    enqueue(200, json("{'configVersion':1}"));

    remote.heartbeat(new ChildModeDtos.HeartbeatRequest());

    server.takeRequest(5, TimeUnit.SECONDS);
    assertEquals("/api/v1/device/token/refresh", server.takeRequest(5, TimeUnit.SECONDS).getTarget());
    assertEquals("Bearer device-access-2", server.takeRequest(5, TimeUnit.SECONDS).getHeaders().get("Authorization"));
    assertEquals("device-refresh-2", session.refreshToken());
  }

  @Test
  public void renovacionRechazada_desvinculaLocalmente() {
    enqueue(401, "");
    enqueue(401, json("{'code':'AUT-003'}"));
    assertThrows(IOException.class, () -> remote.heartbeat(new ChildModeDtos.HeartbeatRequest()));
    assertNull(session.session());
    DeviceTokenRefresher refresher =
        new DeviceTokenRefresher(retrofit(new OkHttpClient()).create(ChildModeApi.class), TestAppModule.CLOCK);
    enqueue(200, json("{'accessToken':'a'}"));
    assertNull(refresher.refresh("r"));
  }

  @Test
  public void reintento_putSeRepiteAnte503YPostNo() throws Exception {
    enqueue(503, "");
    enqueue(204, "");
    remote.pushToken("fcm-2");
    assertEquals(2, server.getRequestCount());

    enqueue(503, "");
    assertThrows(IOException.class, () -> remote.location(new ChildModeDtos.LocationRequest()));
    assertEquals(3, server.getRequestCount());

  }

  @Test
  public void reintento_agotadoDevuelveLaUltimaRespuestaOElError() throws Exception {
    for (int i = 0; i < 3; i++) {
      enqueue(503, "");
    }
    assertThrows(IOException.class, () -> remote.pushToken("fcm-3"));
    assertEquals(3, server.getRequestCount());
    OkHttpClient client = new OkHttpClient.Builder().addInterceptor(new RetryInterceptor()).build();
    server.close();
    assertThrows(IOException.class, () -> client.newCall(new Request.Builder().url("http://127.0.0.1:1/x").build()).execute());
  }


  @Test
  public void lectura_seConvierteDesdeLocation() {
    LocationReading reading = new LocationReading(1, 2, 3, Instant.EPOCH, true);
    assertTrue(reading.isMock());
  }
}
