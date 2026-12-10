package mx.saferoute.domain.model.family;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Se creó un grupo familiar con su tutor principal (RF-010). */
public record FamilyGroupCreated(
    FamilyGroupId familyGroupId, GuardianId ownerId, Instant occurredAt) implements DomainEvent {}
