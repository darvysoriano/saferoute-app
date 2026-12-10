package mx.saferoute.domain.model.child;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.family.FamilyGroupId;

/** Se dio de alta un menor en el grupo (RF-014). */
public record ChildRegistered(ChildId childId, FamilyGroupId familyGroupId, Instant occurredAt)
    implements DomainEvent {}
