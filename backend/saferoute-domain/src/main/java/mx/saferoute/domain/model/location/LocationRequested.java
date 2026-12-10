package mx.saferoute.domain.model.location;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** Se pidió una ubicación al dispositivo: se envía LOCATION_REQUEST por FCM. */
public record LocationRequested(
    LocationRequestId locationRequestId,
    ChildId childId,
    LocationRequestReason reason,
    Instant deadline,
    Instant occurredAt)
    implements DomainEvent {}
