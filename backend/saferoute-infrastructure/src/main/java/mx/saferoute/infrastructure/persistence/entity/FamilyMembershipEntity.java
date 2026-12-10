package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Fila de la tabla family_membership; created_at es la fecha de ingreso al grupo. */
@Entity
@Table(name = "family_membership")
public class FamilyMembershipEntity {

  @Id
  @Column(name = "family_membership_id", nullable = false, updatable = false)
  private UUID familyMembershipId;

  @Column(name = "family_group_id", nullable = false, updatable = false)
  private UUID familyGroupId;

  @Column(name = "guardian_id", nullable = false, updatable = false)
  private UUID guardianId;

  @Column(name = "role", nullable = false)
  private String role;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public UUID getFamilyMembershipId() {
    return familyMembershipId;
  }

  public void setFamilyMembershipId(UUID familyMembershipId) {
    this.familyMembershipId = familyMembershipId;
  }

  public UUID getFamilyGroupId() {
    return familyGroupId;
  }

  public void setFamilyGroupId(UUID familyGroupId) {
    this.familyGroupId = familyGroupId;
  }

  public UUID getGuardianId() {
    return guardianId;
  }

  public void setGuardianId(UUID guardianId) {
    this.guardianId = guardianId;
  }

  public String getRole() {
    return role;
  }

  public void setRole(String role) {
    this.role = role;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}
