package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import org.jspecify.annotations.Nullable;

/** No hubo llegada a la hora esperada más la tolerancia (RF-034). */
public record ArrivalOverdue(
    WatchSessionId watchSessionId,
    ChildId childId,
    DestinationId destinationId,
    @Nullable LocationFix lastKnownLocation,
    Instant occurredAt)
    implements DomainEvent {}
