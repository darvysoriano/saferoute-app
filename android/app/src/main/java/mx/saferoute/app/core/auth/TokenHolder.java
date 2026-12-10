package mx.saferoute.app.core.auth;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Tokens de una sesión renovable (tutor o dispositivo del menor) para TokenAuthenticator. */
public interface TokenHolder extends AccessTokenProvider {

  @Nullable String refreshToken();

  void updateTokens(String accessToken, Instant expiresAt, String refreshToken);

  /** La renovación falló: la sesión termina. */
  void clear();
}
