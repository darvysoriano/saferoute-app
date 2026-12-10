package mx.saferoute.domain.model.location;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** Venció el plazo sin respuesta del dispositivo. */
public record LocationRequestTimedOut(
    LocationRequestId locationRequestId,
    ChildId childId,
    LocationRequestReason reason,
    Instant occurredAt)
    implements DomainEvent {}
