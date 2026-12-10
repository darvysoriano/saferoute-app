package mx.saferoute.application.dto;

import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.GuardianId;

/**
 * Grupo visto desde uno de sus tutores (RF-013).
 *
 * @param role rol del tutor que consulta
 * @param memberCount tutores activos del grupo
 */
public record FamilyGroupSummary(
    FamilyGroupId familyGroupId,
    DisplayName name,
    MembershipRole role,
    GuardianId ownerGuardianId,
    int memberCount) {}
