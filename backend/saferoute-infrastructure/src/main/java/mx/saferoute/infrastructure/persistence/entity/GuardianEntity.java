package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla guardian. */
@Entity
@Table(name = "guardian")
public class GuardianEntity {

  @Id
  @Column(name = "guardian_id", nullable = false, updatable = false)
  private UUID guardianId;

  @Column(name = "email", nullable = false)
  private String email;

  @Column(name = "password_hash")
  private @Nullable String passwordHash;

  @Column(name = "display_name", nullable = false)
  private String displayName;

  @Column(name = "phone_number")
  private @Nullable String phoneNumber;

  @Column(name = "photo_url")
  private @Nullable String photoUrl;

  @Column(name = "is_email_verified", nullable = false)
  private boolean isEmailVerified;

  @Column(name = "deletion_requested_at")
  private @Nullable Instant deletionRequestedAt;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getGuardianId() {
    return guardianId;
  }

  public void setGuardianId(UUID guardianId) {
    this.guardianId = guardianId;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public @Nullable String getPasswordHash() {
    return passwordHash;
  }

  public void setPasswordHash(@Nullable String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public String getDisplayName() {
    return displayName;
  }

  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public @Nullable String getPhoneNumber() {
    return phoneNumber;
  }

  public void setPhoneNumber(@Nullable String phoneNumber) {
    this.phoneNumber = phoneNumber;
  }

  public @Nullable String getPhotoUrl() {
    return photoUrl;
  }

  public void setPhotoUrl(@Nullable String photoUrl) {
    this.photoUrl = photoUrl;
  }

  public boolean isEmailVerified() {
    return isEmailVerified;
  }

  public void setIsEmailVerified(boolean isEmailVerified) {
    this.isEmailVerified = isEmailVerified;
  }

  public @Nullable Instant getDeletionRequestedAt() {
    return deletionRequestedAt;
  }

  public void setDeletionRequestedAt(@Nullable Instant deletionRequestedAt) {
    this.deletionRequestedAt = deletionRequestedAt;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
