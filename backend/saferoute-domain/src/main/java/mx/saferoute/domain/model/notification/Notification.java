package mx.saferoute.domain.model.notification;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/** Agregado Notification: una por evento y tutor (uq_notification_safety_event_id_guardian_id). */
public final class Notification extends AggregateRoot<NotificationId> {

  /** Intentos de envío antes de dar la notificación por fallida (SDD §10.4). */
  public static final int MAX_ATTEMPTS = 5;

  private final NotificationId id;
  private final SafetyEventId safetyEventId;
  private final GuardianId guardianId;
  private final NotificationPriority priority;
  private NotificationStatus status;
  private int attempts;
  private @Nullable String providerMessageId;
  private @Nullable String lastErrorCode;
  private @Nullable Instant sentAt;
  private @Nullable Instant readAt;

  private Notification(
      NotificationId id,
      SafetyEventId safetyEventId,
      GuardianId guardianId,
      NotificationPriority priority,
      NotificationStatus status,
      int attempts,
      @Nullable String providerMessageId,
      @Nullable String lastErrorCode,
      @Nullable Instant sentAt,
      @Nullable Instant readAt) {
    this.id = Objects.requireNonNull(id, "id");
    this.safetyEventId = Objects.requireNonNull(safetyEventId, "safetyEventId");
    this.guardianId = Objects.requireNonNull(guardianId, "guardianId");
    this.priority = Objects.requireNonNull(priority, "priority");
    this.status = Objects.requireNonNull(status, "status");
    this.attempts = attempts;
    this.providerMessageId = providerMessageId;
    this.lastErrorCode = lastErrorCode;
    this.sentAt = sentAt;
    this.readAt = readAt;
  }

  /** Notificación por enviar. */
  public static Notification pending(
      SafetyEventId safetyEventId, GuardianId guardianId, NotificationPriority priority) {
    return new Notification(
        NotificationId.newId(),
        safetyEventId,
        guardianId,
        priority,
        NotificationStatus.PENDING,
        0,
        null,
        null,
        null,
        null);
  }

  /** Notificación que no se envía por preferencia del tutor; queda en la bandeja. */
  public static Notification skipped(
      SafetyEventId safetyEventId, GuardianId guardianId, NotificationPriority priority) {
    return new Notification(
        NotificationId.newId(),
        safetyEventId,
        guardianId,
        priority,
        NotificationStatus.SKIPPED,
        0,
        null,
        null,
        null,
        null);
  }

  /** Reconstruye el agregado desde persistencia. */
  public static Notification rehydrate(
      NotificationId id,
      SafetyEventId safetyEventId,
      GuardianId guardianId,
      NotificationPriority priority,
      NotificationStatus status,
      int attempts,
      @Nullable String providerMessageId,
      @Nullable String lastErrorCode,
      @Nullable Instant sentAt,
      @Nullable Instant readAt) {
    return new Notification(
        id,
        safetyEventId,
        guardianId,
        priority,
        status,
        attempts,
        providerMessageId,
        lastErrorCode,
        sentAt,
        readAt);
  }

  /** Solo una notificación pendiente se despacha; las demás tareas son obsoletas. */
  public boolean isDispatchable() {
    return status == NotificationStatus.PENDING;
  }

  public void markSent(String newProviderMessageId, Instant now) {
    if (status == NotificationStatus.PENDING) {
      attempts++;
      status = NotificationStatus.SENT;
      providerMessageId = Objects.requireNonNull(newProviderMessageId, "newProviderMessageId");
      sentAt = now;
    }
  }

  /**
   * Registra un intento fallido. Devuelve {@code true} si debe reintentarse: el error es
   * transitorio y quedan intentos. Si no, la notificación queda fallida.
   */
  public boolean registerFailure(String errorCode, boolean isTransient) {
    if (status != NotificationStatus.PENDING) {
      return false;
    }
    attempts++;
    lastErrorCode = Objects.requireNonNull(errorCode, "errorCode");
    if (isTransient && attempts < MAX_ATTEMPTS) {
      return true;
    }
    status = NotificationStatus.FAILED;
    return false;
  }

  public void markRead(Instant now) {
    if (readAt == null) {
      readAt = now;
    }
  }

  @Override
  public NotificationId id() {
    return id;
  }

  public SafetyEventId safetyEventId() {
    return safetyEventId;
  }

  public GuardianId guardianId() {
    return guardianId;
  }

  public NotificationPriority priority() {
    return priority;
  }

  public NotificationStatus status() {
    return status;
  }

  public int attempts() {
    return attempts;
  }

  public Optional<String> providerMessageId() {
    return Optional.ofNullable(providerMessageId);
  }

  public Optional<String> lastErrorCode() {
    return Optional.ofNullable(lastErrorCode);
  }

  public Optional<Instant> sentAt() {
    return Optional.ofNullable(sentAt);
  }

  public Optional<Instant> readAt() {
    return Optional.ofNullable(readAt);
  }
}
