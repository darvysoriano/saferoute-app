package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import org.jspecify.annotations.Nullable;

/** Llegada validada del menor (RF-030); tardía si ya se había alertado la no llegada. */
public record ArrivalRecorded(
    WatchSessionId watchSessionId,
    ChildId childId,
    DestinationId destinationId,
    boolean isLate,
    DetectedBy detectedBy,
    @Nullable LocationFix location,
    Instant occurredAt)
    implements DomainEvent {}
