package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import org.jspecify.annotations.Nullable;

/** Regreso al destino tras una salida (RF-033). */
public record ReturnRecorded(
    WatchSessionId watchSessionId,
    ChildId childId,
    DestinationId destinationId,
    DetectedBy detectedBy,
    @Nullable LocationFix location,
    Instant occurredAt)
    implements DomainEvent {}
