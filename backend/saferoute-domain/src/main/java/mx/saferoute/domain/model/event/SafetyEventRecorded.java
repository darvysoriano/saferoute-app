package mx.saferoute.domain.model.event;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import org.jspecify.annotations.Nullable;

/** Se registró un evento de seguridad: dispara notificaciones y el canal en tiempo real. */
public record SafetyEventRecorded(
    SafetyEventId safetyEventId,
    SafetyEventType type,
    ChildId childId,
    @Nullable DestinationId destinationId,
    Instant occurredAt)
    implements DomainEvent {}
