package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla pairing_code. */
@Entity
@Table(name = "pairing_code")
public class PairingCodeEntity {

  @Id
  @Column(name = "pairing_code_id", nullable = false, updatable = false)
  private UUID pairingCodeId;

  @Column(name = "child_id", nullable = false, updatable = false)
  private UUID childId;

  @Column(name = "code_hash", nullable = false, updatable = false)
  private String codeHash;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "created_by_guardian_id", updatable = false)
  private @Nullable UUID createdByGuardianId;

  @Column(name = "redeemed_at")
  private @Nullable Instant redeemedAt;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getPairingCodeId() {
    return pairingCodeId;
  }

  public void setPairingCodeId(UUID pairingCodeId) {
    this.pairingCodeId = pairingCodeId;
  }

  public UUID getChildId() {
    return childId;
  }

  public void setChildId(UUID childId) {
    this.childId = childId;
  }

  public String getCodeHash() {
    return codeHash;
  }

  public void setCodeHash(String codeHash) {
    this.codeHash = codeHash;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public void setExpiresAt(Instant expiresAt) {
    this.expiresAt = expiresAt;
  }

  public @Nullable UUID getCreatedByGuardianId() {
    return createdByGuardianId;
  }

  public void setCreatedByGuardianId(@Nullable UUID createdByGuardianId) {
    this.createdByGuardianId = createdByGuardianId;
  }

  public @Nullable Instant getRedeemedAt() {
    return redeemedAt;
  }

  public void setRedeemedAt(@Nullable Instant redeemedAt) {
    this.redeemedAt = redeemedAt;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
