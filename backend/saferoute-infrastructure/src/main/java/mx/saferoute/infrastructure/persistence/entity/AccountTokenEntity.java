package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla account_token. */
@Entity
@Table(name = "account_token")
public class AccountTokenEntity {

  @Id
  @Column(name = "account_token_id", nullable = false, updatable = false)
  private UUID accountTokenId;

  @Column(name = "guardian_id", nullable = false, updatable = false)
  private UUID guardianId;

  @Column(name = "purpose", nullable = false, updatable = false)
  private String purpose;

  @Column(name = "token_hash", nullable = false, updatable = false)
  private String tokenHash;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private @Nullable Instant usedAt;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getAccountTokenId() {
    return accountTokenId;
  }

  public void setAccountTokenId(UUID accountTokenId) {
    this.accountTokenId = accountTokenId;
  }

  public UUID getGuardianId() {
    return guardianId;
  }

  public void setGuardianId(UUID guardianId) {
    this.guardianId = guardianId;
  }

  public String getPurpose() {
    return purpose;
  }

  public void setPurpose(String purpose) {
    this.purpose = purpose;
  }

  public String getTokenHash() {
    return tokenHash;
  }

  public void setTokenHash(String tokenHash) {
    this.tokenHash = tokenHash;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public void setExpiresAt(Instant expiresAt) {
    this.expiresAt = expiresAt;
  }

  public @Nullable Instant getUsedAt() {
    return usedAt;
  }

  public void setUsedAt(@Nullable Instant usedAt) {
    this.usedAt = usedAt;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
