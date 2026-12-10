package mx.saferoute.application.dto;

import java.time.Instant;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.notification.NotificationId;
import mx.saferoute.domain.model.notification.NotificationPriority;
import mx.saferoute.domain.model.notification.NotificationStatus;
import org.jspecify.annotations.Nullable;

/**
 * Entrada de la bandeja del tutor (GET /me/notifications). Sin nombres: la app los resuelve con su
 * caché, como en el push (RF-038).
 *
 * @param status sent o skipped: un aviso desactivado sigue visible en la bandeja (RF-039)
 */
public record InboxItem(
    NotificationId notificationId,
    SafetyEventId safetyEventId,
    SafetyEventType type,
    ChildId childId,
    @Nullable DestinationId destinationId,
    Instant occurredAt,
    NotificationPriority priority,
    NotificationStatus status,
    boolean isLocationUnverified,
    @Nullable Instant readAt) {}
