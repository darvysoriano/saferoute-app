package mx.saferoute.app.feature.inbox.data;

import java.time.Instant;
import mx.saferoute.app.feature.events.data.EventType;
import org.jspecify.annotations.Nullable;

/**
 * Aviso de la bandeja. Los nombres salen de la caché local (el servidor no los envía, igual que en
 * el push); si faltan, la pantalla usa un texto genérico.
 */
public record InboxEntry(
    String notificationId,
    String safetyEventId,
    EventType type,
    String childId,
    @Nullable String destinationId,
    @Nullable String childName,
    @Nullable String destinationName,
    Instant occurredAt,
    boolean isHighPriority,
    boolean isLocationUnverified,
    @Nullable Instant readAt) {

  public boolean isRead() {
    return readAt != null;
  }

  public InboxEntry markedRead(Instant at) {
    return isRead()
        ? this
        : new InboxEntry(
            notificationId, safetyEventId, type, childId, destinationId, childName,
            destinationName, occurredAt, isHighPriority, isLocationUnverified, at);
  }
}
