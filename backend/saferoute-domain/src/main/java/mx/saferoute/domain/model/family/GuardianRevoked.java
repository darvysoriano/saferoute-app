package mx.saferoute.domain.model.family;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.guardian.GuardianId;

/** El tutor principal revocó a un tutor: pierde el acceso de inmediato (RF-012). */
public record GuardianRevoked(
    FamilyGroupId familyGroupId, GuardianId guardianId, GuardianId revokedBy, Instant occurredAt)
    implements DomainEvent {}
