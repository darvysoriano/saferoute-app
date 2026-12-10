package mx.saferoute.app.core.network;

import mx.saferoute.app.core.auth.TokenHolder;
import mx.saferoute.app.core.auth.TokenRefresher;
import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import org.jspecify.annotations.Nullable;

/**
 * Renueva el token de acceso ante un 401 y repite la petición una vez (SDD §7.2). Si la renovación
 * falla, cierra la sesión local (tutor o dispositivo del menor).
 */
public final class TokenAuthenticator implements Authenticator {

  private final TokenHolder session;
  private final TokenRefresher refresher;

  public TokenAuthenticator(TokenHolder session, TokenRefresher refresher) {
    this.session = session;
    this.refresher = refresher;
  }

  @Override
  public @Nullable Request authenticate(@Nullable Route route, Response response) {
    if (response.priorResponse() != null) {
      return null; // Ya se reintentó con un token nuevo: no insistir.
    }
    String sent = bearer(response.request());
    synchronized (session) {
      String current = session.currentAccessToken();
      if (current == null) {
        return null;
      }
      if (!current.equals(sent)) {
        return withToken(response.request(), current); // Otro hilo ya lo renovó.
      }
      String refreshToken = session.refreshToken();
      TokenRefresher.Tokens tokens = refreshToken == null ? null : refresher.refresh(refreshToken);
      if (tokens == null) {
        session.clear();
        return null;
      }
      session.updateTokens(tokens.accessToken(), tokens.accessTokenExpiresAt(), tokens.refreshToken());
      return withToken(response.request(), tokens.accessToken());
    }
  }

  private static @Nullable String bearer(Request request) {
    String header = request.header("Authorization");
    return header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
  }

  private static Request withToken(Request request, String token) {
    return request.newBuilder().header("Authorization", "Bearer " + token).build();
  }
}
