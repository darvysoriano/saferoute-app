package mx.saferoute.app.feature.family.data;

import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.network.ApiCalls;
import mx.saferoute.app.feature.family.data.FamilyDtos.GroupDetailDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.GroupSummaryDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.InvitationDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.InvitationRequest;

/** Fuente remota del grupo familiar. */
public interface FamilyRemote {

  List<GroupSummaryDto> groups() throws IOException;

  GroupDetailDto group(String familyGroupId) throws IOException;

  InvitationDto invite(String familyGroupId) throws IOException;

  void revoke(String familyGroupId, String guardianId) throws IOException;

  GroupDetailDto rename(String familyGroupId, String name) throws IOException;

  GroupSummaryDto accept(String token) throws IOException;

  static FamilyRemote of(FamilyApi api) {
    return new FamilyRemote() {
      @Override
      public List<GroupSummaryDto> groups() throws IOException {
        return ApiCalls.execute(api.groups());
      }

      @Override
      public GroupDetailDto group(String familyGroupId) throws IOException {
        return ApiCalls.execute(api.group(familyGroupId));
      }

      @Override
      public InvitationDto invite(String familyGroupId) throws IOException {
        return ApiCalls.execute(api.invite(familyGroupId, new InvitationRequest()));
      }

      @Override
      public void revoke(String familyGroupId, String guardianId) throws IOException {
        ApiCalls.executeEmpty(api.revoke(familyGroupId, guardianId));
      }

      @Override
      public GroupDetailDto rename(String familyGroupId, String name) throws IOException {
        FamilyDtos.RenameRequest request = new FamilyDtos.RenameRequest();
        request.name = name;
        return ApiCalls.execute(api.rename(familyGroupId, request));
      }

      @Override
      public GroupSummaryDto accept(String token) throws IOException {
        return ApiCalls.execute(api.accept(token));
      }
    };
  }
}
