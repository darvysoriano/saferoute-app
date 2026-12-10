package mx.saferoute.app.core.account;

import java.io.IOException;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.auth.TokenRefresher;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.network.RemoteException;
import org.jspecify.annotations.Nullable;

/**
 * Cuenta del tutor: inicio y cierre de sesión, registro, aviso, consentimientos, perfil,
 * preferencias y eliminación (RF-001 a RF-006, RF-053, RF-060, RF-061). Métodos bloqueantes: se
 * llaman desde un hilo de fondo. También renueva los tokens para TokenAuthenticator.
 */
@Singleton
public class AccountRepository implements TokenRefresher {

  private final AccountRemote remote;
  private final SessionManager session;
  private final PushRegistration push;

  @Inject
  public AccountRepository(AccountRemote remote, SessionManager session, PushRegistration push) {
    this.remote = remote;
    this.session = session;
    this.push = push;
  }

  public Outcome<Session> login(String email, String password) {
    try {
      return start(remote.login(email.trim(), password));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-001: crea la cuenta y su grupo (RF-010) con el aviso aceptado (RF-060). */
  public Outcome<Session> register(
      String displayName, String email, String password, String noticeVersion) {
    try {
      return start(remote.register(displayName.trim(), email.trim(), password, noticeVersion));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /**
   * RF-002: inicio de sesión o alta con Google. Una cuenta nueva exige la versión del aviso
   * aceptada; sin ella el servidor responde PRV-001 y la app pide aceptarlo.
   */
  public Outcome<Session> signInWithGoogle(String idToken, @Nullable String noticeVersion) {
    try {
      return start(remote.google(idToken, noticeVersion));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-003: token del enlace del correo; AUT-006 si está usado o vencido. */
  public Outcome<Boolean> verifyEmail(String token) {
    try {
      remote.verifyEmail(token);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-004: nueva contraseña con el token del enlace; el servidor revoca las sesiones abiertas. */
  public Outcome<Boolean> resetPassword(String token, String newPassword) {
    try {
      remote.resetPassword(token, newPassword);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-004: siempre responde 202 aunque el correo no exista. */
  public Outcome<Boolean> forgotPassword(String email) {
    try {
      remote.forgotPassword(email.trim());
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<Boolean> resendVerification() {
    try {
      remote.resendVerification();
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<PrivacyNotice> privacyNotice() {
    try {
      PrivacyNotice notice = AccountMapper.notice(remote.privacyNotice());
      return notice == null ? malformed() : Outcome.success(notice);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<Profile> profile() {
    try {
      return profileOutcome(remote.profile());
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-060, RF-061: acepta todos los alcances pendientes de la versión vigente. */
  public Outcome<Profile> acceptConsents(String noticeVersion, List<String> scopes) {
    try {
      return profileOutcome(remote.grantConsents(noticeVersion, scopes));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<Profile> updateDisplayName(String displayName) {
    try {
      Outcome<Profile> outcome = profileOutcome(remote.updateDisplayName(displayName.trim()));
      if (outcome.value() != null) {
        session.updateDisplayName(outcome.value().displayName());
      }
      return outcome;
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<List<Preference>> preferences() {
    try {
      return Outcome.success(AccountMapper.preferences(remote.preferences().preferences));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<List<Preference>> updatePreferences(List<Preference> changes) {
    try {
      return Outcome.success(
          AccountMapper.preferences(
              remote.updatePreferences(changes.stream().map(AccountMapper::dto).toList())
                  .preferences));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** Cierra la sesión aunque el servidor no responda: el token local se borra igual. */
  public void logout() {
    push.onSignedOut();
    String refreshToken = session.refreshToken();
    if (refreshToken != null) {
      try {
        remote.logout(refreshToken);
      } catch (IOException e) {
        // El token caduca solo; no impide cerrar la sesión en el teléfono.
      }
    }
    session.clear();
  }

  /**
   * RF-006: vuelve a iniciar sesión con la contraseña (el servidor exige un inicio de sesión de
   * menos de 5 minutos) y solicita la eliminación; después borra la sesión local.
   */
  public Outcome<Boolean> deleteAccount(String password) {
    Session current = session.session();
    if (current == null) {
      return Outcome.failure(LoadError.UNAUTHORIZED, null);
    }
    Outcome<Session> reauthenticated = login(current.email(), password);
    if (!reauthenticated.isSuccess()) {
      return Outcome.failure(
          java.util.Objects.requireNonNull(reauthenticated.error()), reauthenticated.problemCode());
    }
    try {
      remote.deleteAccount();
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
    push.onSignedOut();
    session.clear();
    return Outcome.success(true);
  }

  @Override
  public @Nullable Tokens refresh(String refreshToken) {
    try {
      return AccountMapper.tokens(remote.refresh(refreshToken));
    } catch (IOException e) {
      return null;
    }
  }

  private Outcome<Session> start(AccountDtos.AuthResponse response) {
    Session started = AccountMapper.session(response);
    if (started == null) {
      return malformed();
    }
    Session previous = session.session();
    // Conserva el grupo elegido si es el mismo tutor (RF-013).
    if (previous != null
        && previous.guardianId().equals(started.guardianId())
        && previous.familyGroupId() != null) {
      started =
          new Session(
              started.guardianId(),
              started.displayName(),
              started.email(),
              started.accessToken(),
              started.accessTokenExpiresAt(),
              started.refreshToken(),
              previous.familyGroupId());
    }
    session.start(started);
    push.onSignedIn();
    return Outcome.success(started);
  }

  private static Outcome<Profile> profileOutcome(AccountDtos.ProfileDto dto) {
    Profile profile = AccountMapper.profile(dto);
    return profile == null ? malformed() : Outcome.success(profile);
  }

  private static <T> Outcome<T> malformed() {
    return Outcome.failure(LoadError.SERVER, null);
  }
}
