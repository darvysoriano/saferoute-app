package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;
import org.jspecify.annotations.Nullable;

/**
 * Consentimiento otorgado por el tutor para una versión del aviso de privacidad. Entidad del
 * agregado Guardian.
 */
public record Consent(
    UUID consentId,
    ConsentScope scope,
    String privacyNoticeVersion,
    Instant grantedAt,
    @Nullable Instant revokedAt) {

  public Consent {
    Objects.requireNonNull(consentId, "consentId");
    Objects.requireNonNull(scope, "scope");
    Objects.requireNonNull(privacyNoticeVersion, "privacyNoticeVersion");
    Objects.requireNonNull(grantedAt, "grantedAt");
    if (revokedAt != null && revokedAt.isBefore(grantedAt)) {
      throw new IllegalArgumentException("La revocación no puede ser anterior al otorgamiento");
    }
  }

  static Consent grant(ConsentScope scope, String privacyNoticeVersion, Instant now) {
    return new Consent(UuidV7.next(), scope, privacyNoticeVersion, now, null);
  }

  public boolean isEffective() {
    return revokedAt == null;
  }

  public boolean covers(ConsentScope requiredScope, String currentNoticeVersion) {
    return isEffective()
        && scope == requiredScope
        && privacyNoticeVersion.equals(currentNoticeVersion);
  }

  Consent revoke(Instant now) {
    return isEffective()
        ? new Consent(consentId, scope, privacyNoticeVersion, grantedAt, now)
        : this;
  }
}
