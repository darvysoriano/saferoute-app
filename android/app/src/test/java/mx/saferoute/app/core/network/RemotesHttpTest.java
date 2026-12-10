package mx.saferoute.app.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.TimeUnit;
import mx.saferoute.app.core.account.AccountApi;
import mx.saferoute.app.core.account.AccountDtos;
import mx.saferoute.app.core.account.AccountRemote;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.feature.children.data.ChildrenApi;
import mx.saferoute.app.feature.children.data.ChildrenRemote;
import mx.saferoute.app.feature.dashboard.data.DashboardApi;
import mx.saferoute.app.feature.dashboard.data.DashboardRemote;
import mx.saferoute.app.feature.destinations.data.DestinationDtos;
import mx.saferoute.app.feature.destinations.data.DestinationsApi;
import mx.saferoute.app.feature.destinations.data.DestinationsRemote;
import mx.saferoute.app.feature.events.data.HistoryApi;
import mx.saferoute.app.feature.events.data.HistoryFilter;
import mx.saferoute.app.feature.events.data.HistoryRemote;
import mx.saferoute.app.feature.family.data.FamilyApi;
import mx.saferoute.app.feature.family.data.FamilyRemote;
import mx.saferoute.app.testing.InMemoryKeyValueStore;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import okhttp3.OkHttpClient;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import retrofit2.Retrofit;
import retrofit2.converter.moshi.MoshiConverterFactory;

/**
 * Contrato HTTP de las fuentes remotas: ruta, método, token y JSON (Moshi) contra un servidor
 * simulado; incluye la renovación del token ante un 401 (TokenAuthenticator).
 */
public class RemotesHttpTest {

  @Rule public androidx.arch.core.executor.testing.InstantTaskExecutorRule instant =
      new androidx.arch.core.executor.testing.InstantTaskExecutorRule();

  private final MockWebServer server = new MockWebServer();
  private final SessionManager session = new SessionManager(new InMemoryKeyValueStore());
  private Retrofit retrofit;

  @Before
  public void setUp() throws IOException {
    server.start();
    session.start(new Session("g", "Laura", "l@x.mx", "access-1", Instant.EPOCH, "refresh-1", "fg"));
    OkHttpClient plain = new OkHttpClient.Builder().addInterceptor(new AuthInterceptor(session)).build();
    AccountRemote refreshRemote = AccountRemote.of(retrofit(plain).create(AccountApi.class));
    TokenAuthenticator authenticator =
        new TokenAuthenticator(
            session, token -> mx.saferoute.app.core.account.AccountMapper.tokens(refreshQuietly(refreshRemote, token)));
    retrofit = retrofit(plain.newBuilder().authenticator(authenticator).build());
  }

  private static AccountDtos.TokensDto refreshQuietly(AccountRemote remote, String token) {
    try {
      return remote.refresh(token);
    } catch (IOException e) {
      return null;
    }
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

  private RecordedRequest take() throws InterruptedException {
    return server.takeRequest(5, TimeUnit.SECONDS);
  }

  @Test
  public void cuenta_rutasCuerposYErrores() throws Exception {
    AccountRemote remote = AccountRemote.of(retrofit.create(AccountApi.class));
    String auth =
        "{\"guardian\":{\"guardianId\":\"g\",\"email\":\"l@x.mx\",\"displayName\":\"Laura\",\"isEmailVerified\":true},"
            + "\"familyGroupId\":\"fg\",\"tokens\":{\"accessToken\":\"a\",\"accessTokenExpiresAt\":\"2026-11-14T12:00:00Z\",\"refreshToken\":\"r\"}}";
    enqueue(200, auth);
    assertEquals("g", remote.login("l@x.mx", "pw").guardian.guardianId);
    RecordedRequest login = take();
    assertEquals("POST", login.getMethod());
    assertEquals("/api/v1/auth/login", login.getTarget());
    assertTrue(login.getBody().utf8().contains("\"email\":\"l@x.mx\""));

    enqueue(201, auth);
    remote.register("Laura", "l@x.mx", "pw", "2026-10");
    assertTrue(take().getBody().utf8().contains("acceptedPrivacyNoticeVersion"));
    enqueue(200, "{\"accessToken\":\"a2\",\"accessTokenExpiresAt\":\"2026-11-14T12:00:00Z\",\"refreshToken\":\"r2\"}");
    assertEquals("a2", remote.refresh("r").accessToken);
    take();
    for (int i = 0; i < 4; i++) {
      enqueue(204, "");
    }
    remote.logout("r");
    remote.forgotPassword("l@x.mx");
    remote.resendVerification();
    remote.deleteAccount();
    assertEquals("/api/v1/auth/logout", take().getTarget());
    assertEquals("/api/v1/auth/password/forgot", take().getTarget());
    assertEquals("/api/v1/auth/email/resend", take().getTarget());
    assertEquals("DELETE", take().getMethod());

    enqueue(200, "{\"version\":\"2026-10\",\"url\":\"https://x\"}");
    assertEquals("2026-10", remote.privacyNotice().version);
    take();
    String profile = "{\"guardianId\":\"g\",\"pendingConsents\":[\"child_location\"]}";
    enqueue(200, profile);
    enqueue(200, profile);
    enqueue(200, profile);
    assertEquals(List.of("child_location"), remote.profile().pendingConsents);
    remote.updateDisplayName("Laura M.");
    remote.grantConsents("2026-10", List.of("child_location"));
    assertEquals("Bearer access-1", take().getHeaders().get("Authorization"));
    assertEquals("PATCH", take().getMethod());
    assertTrue(take().getBody().utf8().contains("\"scopes\":[\"child_location\"]"));
    String preferences = "{\"preferences\":[{\"eventType\":\"ARRIVAL\",\"isEnabled\":true}]}";
    enqueue(200, preferences);
    enqueue(200, preferences);
    assertEquals(1, remote.preferences().preferences.size());
    remote.updatePreferences(List.of(new AccountDtos.PreferenceDto()));
    take();
    assertEquals("PUT", take().getMethod());

    enqueue(409, "{\"code\":\"AUT-004\",\"title\":\"x\"}");
    RemoteException conflict = assertThrows(RemoteException.class, () -> remote.register("a", "b", "c", "d"));
    assertEquals(409, conflict.httpStatus());
    assertEquals("AUT-004", conflict.problemCode());
    enqueue(500, "sin json");
    assertNull(assertThrows(RemoteException.class, remote::privacyNotice).problemCode());
    enqueue(503, "");
    assertThrows(RemoteException.class, remote::resendVerification);
    enqueue(200, "");
    assertThrows(IOException.class, remote::profile); // Cuerpo vacío: Moshi lanza EOFException.
    assertNull(ApiCalls.problemCode(null));
  }

  @Test
  public void grupoMenoresYDestinos() throws Exception {
    FamilyRemote family = FamilyRemote.of(retrofit.create(FamilyApi.class));
    enqueue(200, "[{\"familyGroupId\":\"fg\",\"name\":\"Familia\",\"role\":\"owner\",\"memberCount\":2}]");
    enqueue(200, "{\"familyGroupId\":\"fg\",\"ownerGuardianId\":\"g\",\"members\":[{\"guardianId\":\"g\"}]}");
    enqueue(201, "{\"inviteUrl\":\"saferoute://x\"}");
    enqueue(204, "");
    assertEquals("fg", family.groups().get(0).familyGroupId);
    assertEquals(1, family.group("fg").members.size());
    assertEquals("saferoute://x", family.invite("fg").inviteUrl);
    family.revoke("fg", "g2");
    assertEquals("/api/v1/family-groups", take().getTarget());
    assertEquals("/api/v1/family-groups/fg", take().getTarget());
    assertEquals("/api/v1/family-groups/fg/invitations", take().getTarget());
    assertEquals("/api/v1/family-groups/fg/members/g2", take().getTarget());

    ChildrenRemote children = ChildrenRemote.of(retrofit.create(ChildrenApi.class));
    String child = "{\"childId\":\"c\",\"displayName\":\"Sofía\",\"birthYear\":2016}";
    enqueue(200, "[" + child + "]");
    enqueue(201, child);
    enqueue(200, child);
    enqueue(204, "");
    enqueue(201, "{\"pairingCode\":\"K7Q2M9\",\"expiresAt\":\"2026-11-14T12:15:00Z\"}");
    enqueue(204, "");
    assertEquals("Sofía", children.children("fg").get(0).displayName);
    children.create("fg", "Sofía", 2016);
    children.update("c", "Sofía", null);
    children.delete("c");
    assertEquals("K7Q2M9", children.pairingCode("c").pairingCode);
    children.unpair("c");
    take();
    assertTrue(take().getBody().utf8().contains("\"birthYear\":2016"));
    assertTrue(take().getBody().utf8().contains("\"clearBirthYear\":true"));
    assertEquals("DELETE", take().getMethod());
    assertEquals("/api/v1/children/c/pairing-codes", take().getTarget());
    assertEquals("/api/v1/children/c/device", take().getTarget());

    DestinationsRemote destinations = DestinationsRemote.of(retrofit.create(DestinationsApi.class));
    String destination = "{\"destinationId\":\"d\",\"name\":\"Escuela\",\"radiusMeters\":150}";
    enqueue(200, "[" + destination + "]");
    enqueue(201, destination);
    enqueue(200, destination);
    enqueue(200, destination);
    enqueue(204, "");
    assertEquals(150, destinations.destinations("fg").get(0).radiusMeters);
    destinations.create("fg", new DestinationDtos.DestinationRequest());
    destinations.update("d", new DestinationDtos.DestinationRequest());
    destinations.changeStatus("d", "paused");
    destinations.delete("d");
    take();
    assertEquals("POST", take().getMethod());
    assertEquals("PUT", take().getMethod());
    assertTrue(take().getBody().utf8().contains("\"status\":\"paused\""));
    assertEquals("DELETE", take().getMethod());
  }

  @Test
  public void panelEHistorial() throws Exception {
    DashboardRemote dashboard = DashboardRemote.of(retrofit.create(DashboardApi.class));
    enqueue(200, "{\"date\":\"2026-11-14\",\"timeZone\":\"UTC\",\"children\":[]}");
    enqueue(200, "{\"period\":\"day\",\"timeZone\":\"UTC\",\"availableFrom\":\"2026-10-15T00:00:00Z\",\"buckets\":[]}");
    enqueue(200, "[{\"destinationId\":\"d\",\"name\":\"Escuela\"}]");
    assertEquals("2026-11-14", dashboard.dashboard("fg", "UTC").date);
    assertEquals("day", dashboard.statistics("fg", "day", "UTC", "c", null).period);
    assertEquals("Escuela", dashboard.destinations("fg").get(0).name);
    assertEquals("/api/v1/family-groups/fg/dashboard?timeZone=UTC", take().getTarget());
    assertEquals("/api/v1/family-groups/fg/statistics?period=day&timeZone=UTC&childId=c", take().getTarget());
    take();

    HistoryRemote history = HistoryRemote.of(retrofit.create(HistoryApi.class));
    enqueue(200, "{\"items\":[],\"isRangeTruncated\":false}");
    HistoryFilter filter =
        HistoryFilter.ALL.withChild("c").withDates(java.time.LocalDate.of(2026, 11, 1), java.time.LocalDate.of(2026, 11, 2));
    history.events("fg", filter, ZoneOffset.UTC, "cur", 50);
    String target = take().getTarget();
    assertTrue(target, target.contains("childId=c"));
    assertTrue(target, target.contains("from=2026-11-01T00%3A00%3A00Z"));
    assertTrue(target, target.contains("cursor=cur"));
    enqueue(200, "{\"items\":[]}");
    history.events("fg", HistoryFilter.ALL, ZoneOffset.UTC, null, 50);
    assertTrue(take().getTarget().contains("sort=desc"));
  }

  @Test
  public void tokenVencido_seRenuevaYSeRepiteUnaVez() throws Exception {
    FamilyRemote family = FamilyRemote.of(retrofit.create(FamilyApi.class));
    enqueue(401, "{\"code\":\"AUT-001\"}");
    enqueue(200, "{\"accessToken\":\"access-2\",\"accessTokenExpiresAt\":\"2026-11-14T12:00:00Z\",\"refreshToken\":\"refresh-2\"}");
    enqueue(200, "[]");

    assertTrue(family.groups().isEmpty());

    assertEquals("Bearer access-1", take().getHeaders().get("Authorization"));
    assertEquals("/api/v1/auth/refresh", take().getTarget());
    assertEquals("Bearer access-2", take().getHeaders().get("Authorization"));
    assertEquals("refresh-2", session.refreshToken());
  }

  @Test
  public void renovacionRechazada_cierraLaSesion() throws Exception {
    FamilyRemote family = FamilyRemote.of(retrofit.create(FamilyApi.class));
    enqueue(401, "");
    enqueue(401, "{\"code\":\"AUT-003\"}");
    assertEquals(401, assertThrows(RemoteException.class, family::groups).httpStatus());
    assertNull(session.session());
    enqueue(401, "");
    assertThrows(RemoteException.class, family::groups);
  }

  @Test
  public void reintentoConTokenNuevo_noInsiste() throws Exception {
    FamilyRemote family = FamilyRemote.of(retrofit.create(FamilyApi.class));
    enqueue(401, "");
    enqueue(200, "{\"accessToken\":\"access-2\",\"accessTokenExpiresAt\":\"2026-11-14T12:00:00Z\",\"refreshToken\":\"refresh-2\"}");
    enqueue(401, "");
    assertThrows(RemoteException.class, family::groups);
    assertEquals(3, server.getRequestCount());
  }

  @Test
  public void tokenYaRenovadoPorOtroHilo_seUsaSinRenovar() {
    TokenAuthenticator authenticator = new TokenAuthenticator(session, token -> null);
    okhttp3.Request request =
        new okhttp3.Request.Builder().url(server.url("/x")).header("Authorization", "Bearer viejo").build();
    okhttp3.Response response =
        new okhttp3.Response.Builder()
            .request(request)
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .build();
    assertEquals("Bearer access-1", authenticator.authenticate(null, response).header("Authorization"));
    okhttp3.Request noHeader = new okhttp3.Request.Builder().url(server.url("/x")).build();
    okhttp3.Response unauthorized = response.newBuilder().request(noHeader).build();
    assertEquals("Bearer access-1", authenticator.authenticate(null, unauthorized).header("Authorization"));
    session.clear();
    assertNull(authenticator.authenticate(null, response));
  }

  @Test
  public void eventosGrupoYCuenta_nuevosEndpoints() throws Exception {
    mx.saferoute.app.feature.inbox.data.InboxRemote inbox =
        mx.saferoute.app.feature.inbox.data.InboxRemote.of(
            retrofit.create(mx.saferoute.app.feature.inbox.data.InboxApi.class));
    enqueue(200, "{\"items\":[{\"notificationId\":\"n-1\",\"safetyEventId\":\"e-1\",\"type\":\"DEPARTURE\","
        + "\"childId\":\"c\",\"occurredAt\":\"2026-11-14T13:42:00Z\",\"priority\":\"high\",\"status\":\"sent\","
        + "\"isLocationUnverified\":true}],\"nextCursor\":\"c-2\"}");
    var page = inbox.inbox(null, 30);
    assertEquals("n-1", page.items.get(0).notificationId);
    assertTrue(page.items.get(0).isLocationUnverified);
    assertEquals("/api/v1/me/notifications?limit=30", take().getTarget());
    enqueue(204, "");
    inbox.markRead("n-1");
    RecordedRequest read = take();
    assertEquals("POST", read.getMethod());
    assertEquals("/api/v1/me/notifications/n-1/read", read.getTarget());

    FamilyRemote family = FamilyRemote.of(retrofit.create(FamilyApi.class));
    enqueue(200, "{\"familyGroupId\":\"fg\",\"name\":\"Familia Soto\",\"ownerGuardianId\":\"g\",\"members\":[]}");
    assertEquals("Familia Soto", family.rename("fg", "Familia Soto").name);
    RecordedRequest rename = take();
    assertEquals("PATCH", rename.getMethod());
    assertEquals("/api/v1/family-groups/fg", rename.getTarget());
    assertTrue(rename.getBody().utf8().contains("\"name\":\"Familia Soto\""));
    enqueue(200, "{\"familyGroupId\":\"fg-2\",\"name\":\"Familia López\",\"role\":\"member\",\"memberCount\":3}");
    assertEquals("fg-2", family.accept("inv-1").familyGroupId);
    assertEquals("/api/v1/invitations/inv-1/accept", take().getTarget());

    AccountRemote account = AccountRemote.of(retrofit.create(AccountApi.class));
    enqueue(200, "{\"guardian\":{\"guardianId\":\"g\",\"email\":\"l@x.mx\",\"displayName\":\"Laura\"},"
        + "\"tokens\":{\"accessToken\":\"a\",\"accessTokenExpiresAt\":\"2026-11-14T18:15:00Z\",\"refreshToken\":\"r\"}}");
    assertEquals("g", account.google("id-token", "2026-10").guardian.guardianId);
    RecordedRequest google = take();
    assertEquals("/api/v1/auth/google", google.getTarget());
    assertTrue(google.getBody().utf8().contains("\"acceptedPrivacyNoticeVersion\":\"2026-10\""));
    enqueue(204, "");
    account.verifyEmail("t-1");
    assertTrue(take().getBody().utf8().contains("\"token\":\"t-1\""));
    enqueue(400, "{\"code\":\"AUT-006\"}");
    RemoteException expired = assertThrows(RemoteException.class, () -> account.resetPassword("t-2", "Nueva2026"));
    assertEquals("AUT-006", expired.problemCode());
    RecordedRequest reset = take();
    assertEquals("/api/v1/auth/password/reset", reset.getTarget());
    assertTrue(reset.getBody().utf8().contains("\"newPassword\":\"Nueva2026\""));
  }
}

