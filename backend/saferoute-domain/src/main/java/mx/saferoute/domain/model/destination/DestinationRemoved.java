package mx.saferoute.domain.model.destination;

import java.time.Instant;
import java.util.Set;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** El destino se eliminó (baja lógica) y sus sesiones se cancelan. */
public record DestinationRemoved(
    DestinationId destinationId, Set<ChildId> childIds, Instant occurredAt)
    implements DomainEvent {}
