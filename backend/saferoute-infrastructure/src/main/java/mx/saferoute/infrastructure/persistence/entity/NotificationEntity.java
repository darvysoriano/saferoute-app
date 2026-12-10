package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla notification; se inserta con SQL directo y se actualiza con JPA. */
@Entity
@Table(name = "notification")
public class NotificationEntity {

  @Id
  @Column(name = "notification_id", nullable = false, updatable = false)
  private UUID notificationId;

  @Column(name = "safety_event_id", nullable = false, updatable = false)
  private UUID safetyEventId;

  @Column(name = "guardian_id", nullable = false, updatable = false)
  private UUID guardianId;

  @Column(name = "priority", nullable = false, updatable = false)
  private String priority;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "attempts", nullable = false)
  private short attempts;

  @Column(name = "provider_message_id")
  private @Nullable String providerMessageId;

  @Column(name = "last_error_code")
  private @Nullable String lastErrorCode;

  @Column(name = "sent_at")
  private @Nullable Instant sentAt;

  @Column(name = "read_at")
  private @Nullable Instant readAt;

  public UUID getNotificationId() {
    return notificationId;
  }

  public void setNotificationId(UUID notificationId) {
    this.notificationId = notificationId;
  }

  public UUID getSafetyEventId() {
    return safetyEventId;
  }

  public void setSafetyEventId(UUID safetyEventId) {
    this.safetyEventId = safetyEventId;
  }

  public UUID getGuardianId() {
    return guardianId;
  }

  public void setGuardianId(UUID guardianId) {
    this.guardianId = guardianId;
  }

  public String getPriority() {
    return priority;
  }

  public void setPriority(String priority) {
    this.priority = priority;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public short getAttempts() {
    return attempts;
  }

  public void setAttempts(short attempts) {
    this.attempts = attempts;
  }

  public @Nullable String getProviderMessageId() {
    return providerMessageId;
  }

  public void setProviderMessageId(@Nullable String providerMessageId) {
    this.providerMessageId = providerMessageId;
  }

  public @Nullable String getLastErrorCode() {
    return lastErrorCode;
  }

  public void setLastErrorCode(@Nullable String lastErrorCode) {
    this.lastErrorCode = lastErrorCode;
  }

  public @Nullable Instant getSentAt() {
    return sentAt;
  }

  public void setSentAt(@Nullable Instant sentAt) {
    this.sentAt = sentAt;
  }

  public @Nullable Instant getReadAt() {
    return readAt;
  }

  public void setReadAt(@Nullable Instant readAt) {
    this.readAt = readAt;
  }
}
