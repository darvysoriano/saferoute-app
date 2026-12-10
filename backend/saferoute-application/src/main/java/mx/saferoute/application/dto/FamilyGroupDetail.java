package mx.saferoute.application.dto;

import java.util.List;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Grupo con sus tutores activos y sus menores (SDD §7.4). */
public record FamilyGroupDetail(
    FamilyGroupId familyGroupId,
    DisplayName name,
    GuardianId ownerGuardianId,
    List<FamilyMemberView> members,
    List<ChildView> children) {

  public FamilyGroupDetail {
    members = List.copyOf(members);
    children = List.copyOf(children);
  }
}
