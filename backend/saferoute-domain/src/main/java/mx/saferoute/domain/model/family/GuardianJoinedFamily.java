package mx.saferoute.domain.model.family;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Un tutor aceptó una invitación y se unió al grupo. */
public record GuardianJoinedFamily(
    FamilyGroupId familyGroupId, GuardianId guardianId, Instant occurredAt)
    implements DomainEvent {}
