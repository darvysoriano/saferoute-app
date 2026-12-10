package mx.saferoute.domain.model.family;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.guardian.GuardianId;

/** El rol de tutor principal pasó a otro tutor (CU-09 3a). */
public record FamilyOwnershipTransferred(
    FamilyGroupId familyGroupId,
    GuardianId previousOwnerId,
    GuardianId newOwnerId,
    Instant occurredAt)
    implements DomainEvent {}
