package mx.saferoute.application.port;

import java.time.Instant;
import java.util.UUID;
import mx.saferoute.application.dto.AccessToken;

/** Emisión de tokens de acceso firmados (JWT ES256, SDD §4.8). */
public interface TokenService {

  /**
   * Emite un token de acceso de corta duración.
   *
   * @param authenticatedAt hora del último inicio de sesión con credenciales (claim auth_time)
   */
  AccessToken issueAccessToken(
      PrincipalType principalType, UUID principalId, Instant authenticatedAt, Instant now);
}
