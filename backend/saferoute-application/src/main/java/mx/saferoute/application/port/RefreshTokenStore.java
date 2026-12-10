package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Tokens de refresco de tutores y dispositivos (tabla refresh_token). */
public interface RefreshTokenStore {

  void save(RefreshToken token);

  Optional<RefreshToken> findByHash(String tokenHash);

  /** Marca el token como rotado por {@code replacedByTokenId}. */
  void markReplaced(UUID refreshTokenId, UUID replacedByTokenId, Instant at);

  void revokeFamily(UUID familyId, Instant at);

  void revokeAllForPrincipal(PrincipalType principalType, UUID principalId, Instant at);
}
