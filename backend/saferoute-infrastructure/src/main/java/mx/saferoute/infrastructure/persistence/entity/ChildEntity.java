package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla child; is_active en falso marca la baja pendiente de borrado (RF-063). */
@Entity
@Table(name = "child")
public class ChildEntity {

  @Id
  @Column(name = "child_id", nullable = false, updatable = false)
  private UUID childId;

  @Column(name = "family_group_id", nullable = false, updatable = false)
  private UUID familyGroupId;

  @Column(name = "display_name", nullable = false)
  private String displayName;

  @Column(name = "birth_year")
  private @Nullable Short birthYear;

  @Column(name = "photo_url")
  private @Nullable String photoUrl;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getChildId() {
    return childId;
  }

  public void setChildId(UUID childId) {
    this.childId = childId;
  }

  public UUID getFamilyGroupId() {
    return familyGroupId;
  }

  public void setFamilyGroupId(UUID familyGroupId) {
    this.familyGroupId = familyGroupId;
  }

  public String getDisplayName() {
    return displayName;
  }

  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public @Nullable Short getBirthYear() {
    return birthYear;
  }

  public void setBirthYear(@Nullable Short birthYear) {
    this.birthYear = birthYear;
  }

  public @Nullable String getPhotoUrl() {
    return photoUrl;
  }

  public void setPhotoUrl(@Nullable String photoUrl) {
    this.photoUrl = photoUrl;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
