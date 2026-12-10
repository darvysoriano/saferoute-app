package mx.saferoute.domain.model.destination;

import java.time.Instant;
import java.util.Set;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/**
 * Cambiaron los datos, horarios o menores del destino: se rematerializan sesiones y se notifica a
 * los dispositivos (RF-025, RF-027).
 */
public record DestinationConfigurationChanged(
    DestinationId destinationId,
    Set<ChildId> affectedChildIds,
    int configVersion,
    Instant occurredAt)
    implements DomainEvent {}
