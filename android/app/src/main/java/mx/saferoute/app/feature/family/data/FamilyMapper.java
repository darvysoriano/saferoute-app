package mx.saferoute.app.feature.family.data;

import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.feature.family.data.FamilyDtos.GroupDetailDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.GroupSummaryDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.MemberDto;
import org.jspecify.annotations.Nullable;

/** Conversión de JSON a modelo del grupo familiar. Un elemento sin identificador se descarta. */
public final class FamilyMapper {

  private FamilyMapper() {}

  public static @Nullable FamilyGroup group(GroupSummaryDto dto) {
    if (dto.familyGroupId == null) {
      return null;
    }
    return new FamilyGroup(
        dto.familyGroupId,
        dto.name == null ? "" : dto.name,
        dto.role == null ? "member" : dto.role,
        dto.memberCount);
  }

  public static List<FamilyGroup> groups(List<GroupSummaryDto> dtos) {
    List<FamilyGroup> groups = new ArrayList<>();
    for (GroupSummaryDto dto : dtos) {
      FamilyGroup group = group(dto);
      if (group != null) {
        groups.add(group);
      }
    }
    return List.copyOf(groups);
  }

  public static @Nullable GroupDetail detail(GroupDetailDto dto) {
    if (dto.familyGroupId == null || dto.ownerGuardianId == null) {
      return null;
    }
    List<GroupDetail.Member> members = new ArrayList<>();
    if (dto.members != null) {
      for (MemberDto member : dto.members) {
        if (member.guardianId != null) {
          members.add(
              new GroupDetail.Member(
                  member.guardianId,
                  member.displayName == null ? "" : member.displayName,
                  member.role == null ? "member" : member.role));
        }
      }
    }
    return new GroupDetail(
        dto.familyGroupId, dto.name == null ? "" : dto.name, dto.ownerGuardianId, List.copyOf(members));
  }
}
