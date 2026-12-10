package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla consent. */
@Entity
@Table(name = "consent")
public class ConsentEntity {

  @Id
  @Column(name = "consent_id", nullable = false, updatable = false)
  private UUID consentId;

  @Column(name = "guardian_id", nullable = false, updatable = false)
  private UUID guardianId;

  @Column(name = "privacy_notice_id", nullable = false, updatable = false)
  private UUID privacyNoticeId;

  @Column(name = "scope", nullable = false, updatable = false)
  private String scope;

  @Column(name = "granted_at", nullable = false, updatable = false)
  private Instant grantedAt;

  @Column(name = "revoked_at")
  private @Nullable Instant revokedAt;

  public UUID getConsentId() {
    return consentId;
  }

  public void setConsentId(UUID consentId) {
    this.consentId = consentId;
  }

  public UUID getGuardianId() {
    return guardianId;
  }

  public void setGuardianId(UUID guardianId) {
    this.guardianId = guardianId;
  }

  public UUID getPrivacyNoticeId() {
    return privacyNoticeId;
  }

  public void setPrivacyNoticeId(UUID privacyNoticeId) {
    this.privacyNoticeId = privacyNoticeId;
  }

  public String getScope() {
    return scope;
  }

  public void setScope(String scope) {
    this.scope = scope;
  }

  public Instant getGrantedAt() {
    return grantedAt;
  }

  public void setGrantedAt(Instant grantedAt) {
    this.grantedAt = grantedAt;
  }

  public @Nullable Instant getRevokedAt() {
    return revokedAt;
  }

  public void setRevokedAt(@Nullable Instant revokedAt) {
    this.revokedAt = revokedAt;
  }
}
