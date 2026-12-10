package mx.saferoute.application.dto;

import java.time.Instant;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Tutor activo de un grupo. Solo su nombre visible: el correo no se comparte con los demás. */
public record FamilyMemberView(
    GuardianId guardianId, DisplayName displayName, MembershipRole role, Instant joinedAt) {}
