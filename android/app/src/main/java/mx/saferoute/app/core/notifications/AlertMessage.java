package mx.saferoute.app.core.notifications;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Mensaje de datos FCM de un evento de seguridad (SDD §10.1): solo identificadores, tipo, hora y
 * prioridad. Es el contrato con NotificationService del backend.
 */
public record AlertMessage(
    AlertKind kind,
    String notificationId,
    String safetyEventId,
    String childId,
    @Nullable String destinationId,
    Instant occurredAt,
    boolean isHighPriority,
    boolean isLocationUnverified) {

  public static final String KIND_SAFETY_EVENT = "SAFETY_EVENT";

  /** Interpreta los datos del mensaje; nulo si no es un evento de seguridad válido. */
  public static @Nullable AlertMessage parse(Map<String, String> data) {
    if (!KIND_SAFETY_EVENT.equals(data.get("kind"))) {
      return null;
    }
    AlertKind kind = AlertKind.from(data.get("type"));
    String notificationId = data.get("notificationId");
    String safetyEventId = data.get("safetyEventId");
    String childId = data.get("childId");
    String occurredAt = data.get("occurredAt");
    if (kind == null
        || notificationId == null
        || safetyEventId == null
        || childId == null
        || occurredAt == null) {
      return null;
    }
    try {
      return new AlertMessage(
          kind,
          notificationId,
          safetyEventId,
          childId,
          data.get("destinationId"),
          Instant.parse(occurredAt),
          "HIGH".equals(data.get("priority")),
          Boolean.parseBoolean(data.get("isLocationUnverified")));
    } catch (DateTimeParseException e) {
      return null;
    }
  }

  public AlertChannel channel() {
    return kind.channelFor(isHighPriority);
  }
}
