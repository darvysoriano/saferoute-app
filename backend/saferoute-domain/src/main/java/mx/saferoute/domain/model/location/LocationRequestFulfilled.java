package mx.saferoute.domain.model.location;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;

/** El dispositivo respondió a tiempo con su ubicación. */
public record LocationRequestFulfilled(
    LocationRequestId locationRequestId,
    ChildId childId,
    LocationRequestReason reason,
    LocationFix location,
    Instant occurredAt)
    implements DomainEvent {}
