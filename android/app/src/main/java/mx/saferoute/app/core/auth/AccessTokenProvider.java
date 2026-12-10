package mx.saferoute.app.core.auth;

import org.jspecify.annotations.Nullable;

/**
 * Token de acceso vigente del tutor. Lo implementará SessionManager con SecureTokenStore; hasta
 * entonces NetworkModule enlaza una implementación sin sesión.
 */
public interface AccessTokenProvider {

  @Nullable String currentAccessToken();
}
