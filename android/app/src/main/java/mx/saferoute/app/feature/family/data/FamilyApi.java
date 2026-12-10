package mx.saferoute.app.feature.family.data;

import java.util.List;
import mx.saferoute.app.feature.family.data.FamilyDtos.GroupDetailDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.GroupSummaryDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.InvitationDto;
import mx.saferoute.app.feature.family.data.FamilyDtos.InvitationRequest;
import mx.saferoute.app.feature.family.data.FamilyDtos.RenameRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** Grupo familiar e invitaciones (SDD §7.4; RF-010 a RF-013). */
public interface FamilyApi {

  @GET("family-groups")
  Call<List<GroupSummaryDto>> groups();

  @GET("family-groups/{familyGroupId}")
  Call<GroupDetailDto> group(@Path("familyGroupId") String familyGroupId);

  /** RF-010: solo el tutor principal; el servidor responde FAM-003 a los demás. */
  @PATCH("family-groups/{familyGroupId}")
  Call<GroupDetailDto> rename(
      @Path("familyGroupId") String familyGroupId, @Body RenameRequest request);

  /** RF-011: acepta el enlace de invitación (saferoute://invitations/accept?token=…). */
  @POST("invitations/{token}/accept")
  Call<GroupSummaryDto> accept(@Path("token") String token);

  @POST("family-groups/{familyGroupId}/invitations")
  Call<InvitationDto> invite(
      @Path("familyGroupId") String familyGroupId, @Body InvitationRequest request);

  @DELETE("family-groups/{familyGroupId}/members/{guardianId}")
  Call<Void> revoke(
      @Path("familyGroupId") String familyGroupId, @Path("guardianId") String guardianId);
}
