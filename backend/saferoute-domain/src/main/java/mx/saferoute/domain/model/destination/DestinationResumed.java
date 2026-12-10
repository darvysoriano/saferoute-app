package mx.saferoute.domain.model.destination;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** El destino se reanudó. */
public record DestinationResumed(DestinationId destinationId, int configVersion, Instant occurredAt)
    implements DomainEvent {}
