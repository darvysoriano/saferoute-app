package mx.saferoute.app.core.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.TokenRefresher;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Cuenta del tutor contra el servidor simulado (RF-001 a RF-006, RF-053, RF-060). */
public class AccountRepositoryTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final TestGraph graph = new TestGraph();
  private final AccountRepository account = graph.account;

  @Test
  public void login_correcto_iniciaSesionYRegistraElPush() {
    Outcome<Session> outcome = account.login(" laura@example.com ", "Escuela2026");

    assertTrue(outcome.isSuccess());
    assertEquals(FakeBackend.GROUP, graph.session.familyGroupId());
    assertEquals("access-1", graph.session.currentAccessToken());
    assertEquals(List.of("in"), graph.pushEvents);
  }

  @Test
  public void login_incorrectoOSinRed_devuelveElCodigo() {
    Outcome<Session> wrong = account.login("laura@example.com", "otra");
    assertEquals(LoadError.UNAUTHORIZED, wrong.error());
    assertEquals("AUT-001", wrong.problemCode());
    graph.backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, account.login("laura@example.com", "Escuela2026").error());
    assertNull(graph.session.session());
  }

  @Test
  public void login_mismoTutor_conservaElGrupoElegido() {
    graph.signedIn();
    graph.session.selectGroup("fg-2");

    account.login("laura@example.com", "Escuela2026");

    assertEquals("fg-2", graph.session.familyGroupId());
  }

  @Test
  public void login_respuestaIncompleta_esErrorDeServidor() {
    AccountRepository broken =
        new AccountRepository(
            new DelegatingRemote(graph.backend.account) {
              @Override
              public AccountDtos.AuthResponse login(String email, String password) {
                return new AccountDtos.AuthResponse();
              }
            },
            graph.session,
            graph.push);
    assertEquals(LoadError.SERVER, broken.login("a@b.mx", "x").error());
  }

  @Test
  public void register_avisoYRecuperacion() {
    assertTrue(account.register(" Ana ", "ana@example.com", "Escuela2026", "2026-10").isSuccess());
    assertEquals("Ana", graph.backend.displayName);
    assertEquals(new PrivacyNotice("2026-10", "https://example.com/aviso"), account.privacyNotice().value());
    assertTrue(account.forgotPassword("ana@example.com").value());
    assertTrue(account.resendVerification().value());
    graph.backend.failure = FakeBackend.http(409, "AUT-004");
    assertEquals("AUT-004", account.register("Ana", "ana@example.com", "Escuela2026", "2026-10").problemCode());
    assertEquals(LoadError.INVALID_REQUEST, account.forgotPassword("x@y.mx").error());
    assertFalse(account.resendVerification().isSuccess());
    assertFalse(account.privacyNotice().isSuccess());
  }

  @Test
  public void perfilYConsentimientos() {
    graph.backend.pendingConsents.add(Profile.CHILD_LOCATION);
    Profile profile = account.profile().value();
    assertTrue(profile.needsConsent());

    Profile accepted = account.acceptConsents("2026-10", List.of(Profile.CHILD_LOCATION)).value();
    assertFalse(accepted.needsConsent());

    graph.signedIn();
    assertEquals("Laura M.", account.updateDisplayName(" Laura M. ").value().displayName());
    assertEquals("Laura M.", graph.session.session().displayName());

    graph.backend.failure = new IOException("sin red");
    assertFalse(account.profile().isSuccess());
    assertFalse(account.acceptConsents("2026-10", List.of()).isSuccess());
    assertFalse(account.updateDisplayName("X").isSuccess());
  }

  @Test
  public void preferencias_seLeenYGuardan() {
    List<Preference> preferences = account.preferences().value();
    assertEquals(2, preferences.size());

    List<Preference> updated = account.updatePreferences(List.of(preferences.get(0).withEnabled(false))).value();
    Preference arrival = updated.stream().filter(p -> p.eventType().equals("ARRIVAL")).findFirst().orElseThrow();
    assertFalse(arrival.isEnabled());
    assertFalse(arrival.isDefault());
    assertTrue(arrival.withPriority(true).isPriority());

    graph.backend.failure = new IOException("sin red");
    assertFalse(account.preferences().isSuccess());
    assertFalse(account.updatePreferences(List.of()).isSuccess());
  }

  @Test
  public void logout_borraLaSesionAunqueFalleElServidor() {
    graph.signedIn();
    graph.backend.failure = new IOException("sin red");

    account.logout();

    assertNull(graph.session.session());
    assertEquals(List.of("out"), graph.pushEvents);
    account.logout();
  }

  @Test
  public void deleteAccount_reautenticaYBorra() {
    assertEquals(LoadError.UNAUTHORIZED, account.deleteAccount("Escuela2026").error());
    graph.signedIn();
    assertEquals("AUT-001", account.deleteAccount("otra").problemCode());

    assertTrue(account.deleteAccount("Escuela2026").value());

    assertNull(graph.session.session());
    assertTrue(graph.backend.calls.contains("delete"));
  }

  @Test
  public void deleteAccount_falloAlBorrar_conservaLaSesion() {
    graph.signedIn();
    AccountRepository failing =
        new AccountRepository(
            new DelegatingRemote(graph.backend.account) {
              @Override
              public void deleteAccount() throws IOException {
                throw FakeBackend.http(401, "AUT-007");
              }
            },
            graph.session,
            graph.push);
    assertEquals("AUT-007", failing.deleteAccount("Escuela2026").problemCode());
    assertNotNull(graph.session.session());
  }

  @Test
  public void refresh_devuelveTokensONulo() {
    TokenRefresher.Tokens tokens = account.refresh("refresh-1");
    assertEquals("access-2", tokens.accessToken());
    graph.backend.failure = new IOException("sin red");
    assertNull(account.refresh("refresh-1"));
  }

  @Test
  public void mapper_respuestasIncompletas_sonNulas() {
    assertNull(AccountMapper.tokens(null));
    AccountDtos.TokensDto badDate = FakeBackend.tokens("a", "r");
    badDate.accessTokenExpiresAt = "mañana";
    assertNull(AccountMapper.tokens(badDate));
    AccountDtos.TokensDto noRefresh = FakeBackend.tokens("a", "r");
    noRefresh.refreshToken = null;
    assertNull(AccountMapper.tokens(noRefresh));
    assertNull(AccountMapper.profile(new AccountDtos.ProfileDto()));
    assertNull(AccountMapper.notice(new AccountDtos.NoticeDto()));
    AccountDtos.AuthResponse noTokens = graph.backend.auth("a@b.mx");
    noTokens.tokens = null;
    assertNull(AccountMapper.session(noTokens));
    AccountDtos.ProfileDto sparse = new AccountDtos.ProfileDto();
    sparse.guardianId = "g";
    Profile profile = AccountMapper.profile(sparse);
    assertEquals("", profile.email());
    assertTrue(profile.pendingConsents().isEmpty());
    AccountDtos.PreferenceDto untyped = new AccountDtos.PreferenceDto();
    assertTrue(AccountMapper.preferences(List.of(untyped)).isEmpty());
    assertTrue(AccountMapper.preferences(null).isEmpty());
    assertEquals(PushRegistration.NONE, PushRegistration.NONE);
    PushRegistration.NONE.onSignedIn();
    PushRegistration.NONE.onSignedOut();
  }

  @Test
  public void google_verificacionYRestablecimiento() {
    assertEquals("AUT-001", account.signInWithGoogle("falso", null).problemCode());
    graph.backend.isGoogleAccountNew = true;
    assertEquals("PRV-001", account.signInWithGoogle(FakeBackend.GOOGLE_ID_TOKEN, null).problemCode());
    assertTrue(account.signInWithGoogle(FakeBackend.GOOGLE_ID_TOKEN, FakeBackend.NOTICE).isSuccess());
    assertEquals(List.of("in"), graph.pushEvents);

    graph.backend.isEmailVerified = false;
    assertEquals("AUT-006", account.verifyEmail("vencido").problemCode());
    assertTrue(account.verifyEmail(FakeBackend.EMAIL_TOKEN).value());
    assertTrue(graph.backend.isEmailVerified);
    assertTrue(account.resetPassword(FakeBackend.EMAIL_TOKEN, "Nueva2026").value());
    assertEquals("AUT-006", account.resetPassword("vencido", "Nueva2026").problemCode());

    graph.backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, account.verifyEmail(FakeBackend.EMAIL_TOKEN).error());
    assertEquals(LoadError.OFFLINE, account.resetPassword(FakeBackend.EMAIL_TOKEN, "Nueva2026").error());
    assertEquals(LoadError.OFFLINE, account.signInWithGoogle(FakeBackend.GOOGLE_ID_TOKEN, null).error());
  }

  /** Remoto que delega en el simulado salvo los métodos sobrescritos. */
  private static class DelegatingRemote implements AccountRemote {
    private final AccountRemote delegate;

    DelegatingRemote(AccountRemote delegate) {
      this.delegate = delegate;
    }

    @Override
    public AccountDtos.AuthResponse google(String idToken, String noticeVersion) throws IOException {
      return delegate.google(idToken, noticeVersion);
    }

    @Override
    public void verifyEmail(String token) throws IOException {
      delegate.verifyEmail(token);
    }

    @Override
    public void resetPassword(String token, String newPassword) throws IOException {
      delegate.resetPassword(token, newPassword);
    }

    @Override
    public AccountDtos.AuthResponse login(String email, String password) throws IOException {
      return delegate.login(email, password);
    }

    @Override
    public AccountDtos.AuthResponse register(String n, String e, String p, String v) throws IOException {
      return delegate.register(n, e, p, v);
    }

    @Override
    public AccountDtos.TokensDto refresh(String refreshToken) throws IOException {
      return delegate.refresh(refreshToken);
    }

    @Override
    public void logout(String refreshToken) throws IOException {
      delegate.logout(refreshToken);
    }

    @Override
    public void forgotPassword(String email) throws IOException {
      delegate.forgotPassword(email);
    }

    @Override
    public void resendVerification() throws IOException {
      delegate.resendVerification();
    }

    @Override
    public AccountDtos.NoticeDto privacyNotice() throws IOException {
      return delegate.privacyNotice();
    }

    @Override
    public AccountDtos.ProfileDto profile() throws IOException {
      return delegate.profile();
    }

    @Override
    public AccountDtos.ProfileDto updateDisplayName(String displayName) throws IOException {
      return delegate.updateDisplayName(displayName);
    }

    @Override
    public void deleteAccount() throws IOException {
      delegate.deleteAccount();
    }

    @Override
    public AccountDtos.ProfileDto grantConsents(String version, List<String> scopes) throws IOException {
      return delegate.grantConsents(version, scopes);
    }

    @Override
    public AccountDtos.PreferencesDto preferences() throws IOException {
      return delegate.preferences();
    }

    @Override
    public AccountDtos.PreferencesDto updatePreferences(List<AccountDtos.PreferenceDto> p) throws IOException {
      return delegate.updatePreferences(p);
    }
  }
}
