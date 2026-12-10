package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Token de refresco rotativo. {@code familyId} agrupa las rotaciones: reutilizar uno ya rotado
 * revoca toda la familia (AUT-003).
 *
 * @param authenticatedAt hora del último inicio de sesión con credenciales; se conserva al rotar
 *     para decidir si la reautenticación es reciente (RF-006)
 */
public record RefreshToken(
    UUID refreshTokenId,
    PrincipalType principalType,
    UUID principalId,
    String tokenHash,
    UUID familyId,
    Instant authenticatedAt,
    @Nullable Instant expiresAt,
    @Nullable Instant revokedAt,
    @Nullable UUID replacedByTokenId) {

  public RefreshToken {
    Objects.requireNonNull(refreshTokenId, "refreshTokenId");
    Objects.requireNonNull(principalType, "principalType");
    Objects.requireNonNull(principalId, "principalId");
    Objects.requireNonNull(tokenHash, "tokenHash");
    Objects.requireNonNull(familyId, "familyId");
    Objects.requireNonNull(authenticatedAt, "authenticatedAt");
  }

  /** Ya rotado o revocado: presentarlo de nuevo indica un posible robo. */
  public boolean isConsumed() {
    return revokedAt != null || replacedByTokenId != null;
  }

  public boolean isExpiredAt(Instant now) {
    return expiresAt != null && !now.isBefore(expiresAt);
  }
}
