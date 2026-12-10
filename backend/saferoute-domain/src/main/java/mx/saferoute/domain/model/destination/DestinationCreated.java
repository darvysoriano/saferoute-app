package mx.saferoute.domain.model.destination;

import java.time.Instant;
import java.util.Set;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;

/** Se creó un destino; los dispositivos de los menores asignados deben sincronizarse. */
public record DestinationCreated(
    DestinationId destinationId,
    FamilyGroupId familyGroupId,
    Set<ChildId> childIds,
    int configVersion,
    Instant occurredAt)
    implements DomainEvent {}
