package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Fila de la tabla family_group. */
@Entity
@Table(name = "family_group")
public class FamilyGroupEntity {

  @Id
  @Column(name = "family_group_id", nullable = false, updatable = false)
  private UUID familyGroupId;

  @Column(name = "name", nullable = false)
  private String name;

  @Column(name = "owner_guardian_id", nullable = false)
  private UUID ownerGuardianId;

  public UUID getFamilyGroupId() {
    return familyGroupId;
  }

  public void setFamilyGroupId(UUID familyGroupId) {
    this.familyGroupId = familyGroupId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public UUID getOwnerGuardianId() {
    return ownerGuardianId;
  }

  public void setOwnerGuardianId(UUID ownerGuardianId) {
    this.ownerGuardianId = ownerGuardianId;
  }
}
