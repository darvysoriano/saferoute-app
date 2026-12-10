package mx.saferoute.application.dto;

import java.time.Instant;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.family.InvitationId;

/**
 * Invitación recién emitida (RF-011).
 *
 * @param token token opaco en claro; solo se devuelve aquí, la base guarda su hash
 */
public record IssuedInvitation(
    InvitationId invitationId, FamilyGroupId familyGroupId, String token, Instant expiresAt) {}
