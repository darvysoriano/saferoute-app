package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla invitation. */
@Entity
@Table(name = "invitation")
public class InvitationEntity {

  @Id
  @Column(name = "invitation_id", nullable = false, updatable = false)
  private UUID invitationId;

  @Column(name = "family_group_id", nullable = false, updatable = false)
  private UUID familyGroupId;

  @Column(name = "invited_by_guardian_id")
  private @Nullable UUID invitedByGuardianId;

  @Column(name = "email")
  private @Nullable String email;

  @Column(name = "token_hash", nullable = false, updatable = false)
  private String tokenHash;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "accepted_at")
  private @Nullable Instant acceptedAt;

  @Column(name = "accepted_by_guardian_id")
  private @Nullable UUID acceptedByGuardianId;

  public UUID getInvitationId() {
    return invitationId;
  }

  public void setInvitationId(UUID invitationId) {
    this.invitationId = invitationId;
  }

  public UUID getFamilyGroupId() {
    return familyGroupId;
  }

  public void setFamilyGroupId(UUID familyGroupId) {
    this.familyGroupId = familyGroupId;
  }

  public @Nullable UUID getInvitedByGuardianId() {
    return invitedByGuardianId;
  }

  public void setInvitedByGuardianId(@Nullable UUID invitedByGuardianId) {
    this.invitedByGuardianId = invitedByGuardianId;
  }

  public @Nullable String getEmail() {
    return email;
  }

  public void setEmail(@Nullable String email) {
    this.email = email;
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

  public @Nullable Instant getAcceptedAt() {
    return acceptedAt;
  }

  public void setAcceptedAt(@Nullable Instant acceptedAt) {
    this.acceptedAt = acceptedAt;
  }

  public @Nullable UUID getAcceptedByGuardianId() {
    return acceptedByGuardianId;
  }

  public void setAcceptedByGuardianId(@Nullable UUID acceptedByGuardianId) {
    this.acceptedByGuardianId = acceptedByGuardianId;
  }
}
