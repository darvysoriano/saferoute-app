package mx.saferoute.api.controller.dto;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import mx.saferoute.application.dto.FamilyGroupDetail;

public record FamilyGroupDetailResponse(
    UUID familyGroupId,
    String name,
    UUID ownerGuardianId,
    List<Member> members,
    List<ChildResponse> children) {

  /** Tutor activo del grupo: solo nombre visible, sin correo. */
  public record Member(UUID guardianId, String displayName, String role, Instant joinedAt) {}

  public static FamilyGroupDetailResponse from(FamilyGroupDetail detail) {
    return new FamilyGroupDetailResponse(
        detail.familyGroupId().value(),
        detail.name().value(),
        detail.ownerGuardianId().value(),
        detail.members().stream()
            .map(member ->
                new Member(
                    member.guardianId().value(),
                    member.displayName().value(),
                    member.role().name().toLowerCase(Locale.ROOT),
                    member.joinedAt()))
            .toList(),
        detail.children().stream().map(ChildResponse::from).toList());
  }
}
