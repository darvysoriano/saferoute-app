package mx.saferoute.app.core.auth;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Renueva el par de tokens con POST /auth/refresh; nulo si el servidor lo rechaza. */
public interface TokenRefresher {

  @Nullable Tokens refresh(String refreshToken);

  record Tokens(String accessToken, Instant accessTokenExpiresAt, String refreshToken) {}
}
