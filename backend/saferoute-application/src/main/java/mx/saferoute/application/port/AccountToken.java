package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/** Token de un solo uso enviado por correo; solo se conserva su hash (tabla account_token). */
public record AccountToken(
    UUID accountTokenId,
    GuardianId guardianId,
    AccountTokenPurpose purpose,
    String tokenHash,
    Instant expiresAt,
    @Nullable Instant usedAt) {

  public AccountToken {
    Objects.requireNonNull(accountTokenId, "accountTokenId");
    Objects.requireNonNull(guardianId, "guardianId");
    Objects.requireNonNull(purpose, "purpose");
    Objects.requireNonNull(tokenHash, "tokenHash");
    Objects.requireNonNull(expiresAt, "expiresAt");
  }

  /** Vigente: no usado y sin vencer. */
  public boolean isUsableAt(Instant now) {
    return usedAt == null && now.isBefore(expiresAt);
  }
}
