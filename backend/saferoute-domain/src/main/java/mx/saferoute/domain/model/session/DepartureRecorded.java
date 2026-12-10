package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import org.jspecify.annotations.Nullable;

/** Salida confirmada del destino tras la llegada (RF-032). */
public record DepartureRecorded(
    WatchSessionId watchSessionId,
    ChildId childId,
    DestinationId destinationId,
    DetectedBy detectedBy,
    @Nullable LocationFix location,
    Instant occurredAt)
    implements DomainEvent {}
