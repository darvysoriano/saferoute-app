package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Fila de la tabla watch_session. Se inserta con SQL directo (INSERT … ON CONFLICT DO NOTHING) y se
 * modifica con JPA; version da bloqueo optimista además del bloqueo por menor.
 */
@Entity
@Table(name = "watch_session")
public class WatchSessionEntity {

  @Id
  @Column(name = "watch_session_id", nullable = false, updatable = false)
  private UUID watchSessionId;

  @Column(name = "destination_schedule_id", nullable = false, updatable = false)
  private UUID destinationScheduleId;

  @Column(name = "destination_id", nullable = false, updatable = false)
  private UUID destinationId;

  @Column(name = "child_id", nullable = false, updatable = false)
  private UUID childId;

  @Column(name = "session_date", nullable = false, updatable = false)
  private LocalDate sessionDate;

  @Column(name = "window_starts_at", nullable = false, updatable = false)
  private Instant windowStartsAt;

  @Column(name = "window_ends_at", nullable = false, updatable = false)
  private Instant windowEndsAt;

  @Column(name = "arrival_deadline_at", updatable = false)
  private @Nullable Instant arrivalDeadlineAt;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "arrived_at")
  private @Nullable Instant arrivedAt;

  @Column(name = "last_departed_at")
  private @Nullable Instant lastDepartedAt;

  @Column(name = "verification_cycle", nullable = false)
  private int verificationCycle;

  @Column(name = "last_verified_at")
  private @Nullable Instant lastVerifiedAt;

  @Column(name = "pending_departure_since")
  private @Nullable Instant pendingDepartureSince;

  @Column(name = "consecutive_failed_checks", nullable = false)
  private short consecutiveFailedChecks;

  @Column(name = "is_offline_alerted", nullable = false)
  private boolean isOfflineAlerted;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  public UUID getWatchSessionId() {
    return watchSessionId;
  }

  public void setWatchSessionId(UUID watchSessionId) {
    this.watchSessionId = watchSessionId;
  }

  public UUID getDestinationScheduleId() {
    return destinationScheduleId;
  }

  public void setDestinationScheduleId(UUID destinationScheduleId) {
    this.destinationScheduleId = destinationScheduleId;
  }

  public UUID getDestinationId() {
    return destinationId;
  }

  public void setDestinationId(UUID destinationId) {
    this.destinationId = destinationId;
  }

  public UUID getChildId() {
    return childId;
  }

  public void setChildId(UUID childId) {
    this.childId = childId;
  }

  public LocalDate getSessionDate() {
    return sessionDate;
  }

  public void setSessionDate(LocalDate sessionDate) {
    this.sessionDate = sessionDate;
  }

  public Instant getWindowStartsAt() {
    return windowStartsAt;
  }

  public void setWindowStartsAt(Instant windowStartsAt) {
    this.windowStartsAt = windowStartsAt;
  }

  public Instant getWindowEndsAt() {
    return windowEndsAt;
  }

  public void setWindowEndsAt(Instant windowEndsAt) {
    this.windowEndsAt = windowEndsAt;
  }

  public @Nullable Instant getArrivalDeadlineAt() {
    return arrivalDeadlineAt;
  }

  public void setArrivalDeadlineAt(@Nullable Instant arrivalDeadlineAt) {
    this.arrivalDeadlineAt = arrivalDeadlineAt;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public @Nullable Instant getArrivedAt() {
    return arrivedAt;
  }

  public void setArrivedAt(@Nullable Instant arrivedAt) {
    this.arrivedAt = arrivedAt;
  }

  public @Nullable Instant getLastDepartedAt() {
    return lastDepartedAt;
  }

  public void setLastDepartedAt(@Nullable Instant lastDepartedAt) {
    this.lastDepartedAt = lastDepartedAt;
  }

  public int getVerificationCycle() {
    return verificationCycle;
  }

  public void setVerificationCycle(int verificationCycle) {
    this.verificationCycle = verificationCycle;
  }

  public @Nullable Instant getLastVerifiedAt() {
    return lastVerifiedAt;
  }

  public void setLastVerifiedAt(@Nullable Instant lastVerifiedAt) {
    this.lastVerifiedAt = lastVerifiedAt;
  }

  public @Nullable Instant getPendingDepartureSince() {
    return pendingDepartureSince;
  }

  public void setPendingDepartureSince(@Nullable Instant pendingDepartureSince) {
    this.pendingDepartureSince = pendingDepartureSince;
  }

  public short getConsecutiveFailedChecks() {
    return consecutiveFailedChecks;
  }

  public void setConsecutiveFailedChecks(short consecutiveFailedChecks) {
    this.consecutiveFailedChecks = consecutiveFailedChecks;
  }

  public boolean isOfflineAlerted() {
    return isOfflineAlerted;
  }

  public void setIsOfflineAlerted(boolean isOfflineAlerted) {
    this.isOfflineAlerted = isOfflineAlerted;
  }

  public long getVersion() {
    return version;
  }

  public void setVersion(long version) {
    this.version = version;
  }
}
