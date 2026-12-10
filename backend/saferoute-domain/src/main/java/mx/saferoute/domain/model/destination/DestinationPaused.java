package mx.saferoute.domain.model.destination;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** El destino se pausó: sus sesiones abiertas se cancelan (RF-025). */
public record DestinationPaused(DestinationId destinationId, int configVersion, Instant occurredAt)
    implements DomainEvent {}
