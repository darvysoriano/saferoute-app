package mx.saferoute.api.controller.dto;

import java.util.Locale;
import java.util.UUID;
import mx.saferoute.application.dto.FamilyGroupSummary;

/** Grupo visto por el tutor que consulta; {@code role} es su rol: owner o member. */
public record FamilyGroupSummaryResponse(
    UUID familyGroupId, String name, String role, UUID ownerGuardianId, int memberCount) {

  public static FamilyGroupSummaryResponse from(FamilyGroupSummary summary) {
    return new FamilyGroupSummaryResponse(
        summary.familyGroupId().value(),
        summary.name().value(),
        summary.role().name().toLowerCase(Locale.ROOT),
        summary.ownerGuardianId().value(),
        summary.memberCount());
  }
}
