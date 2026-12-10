package mx.saferoute.domain.model.child;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.family.FamilyGroupId;

/** Se pidió eliminar al menor: se programa el borrado de sus datos (RF-063). */
public record ChildRemovalRequested(
    ChildId childId, FamilyGroupId familyGroupId, Instant occurredAt) implements DomainEvent {}
