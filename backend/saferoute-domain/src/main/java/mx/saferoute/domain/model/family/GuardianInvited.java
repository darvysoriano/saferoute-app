package mx.saferoute.domain.model.family;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.guardian.GuardianId;

/** El tutor principal emitió una invitación (RF-011). */
public record GuardianInvited(
    FamilyGroupId familyGroupId,
    InvitationId invitationId,
    GuardianId invitedBy,
    Instant occurredAt)
    implements DomainEvent {}
