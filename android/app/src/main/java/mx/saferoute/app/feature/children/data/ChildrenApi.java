package mx.saferoute.app.feature.children.data;

import java.util.List;
import mx.saferoute.app.feature.children.data.ChildrenDtos.ChildDto;
import mx.saferoute.app.feature.children.data.ChildrenDtos.ChildRequest;
import mx.saferoute.app.feature.children.data.ChildrenDtos.PairingCodeDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** Menores y vinculación (SDD §7.5; RF-014 a RF-016, RF-019). */
public interface ChildrenApi {

  @GET("family-groups/{familyGroupId}/children")
  Call<List<ChildDto>> children(@Path("familyGroupId") String familyGroupId);

  @POST("family-groups/{familyGroupId}/children")
  Call<ChildDto> create(@Path("familyGroupId") String familyGroupId, @Body ChildRequest request);

  @PATCH("children/{childId}")
  Call<ChildDto> update(@Path("childId") String childId, @Body ChildRequest request);

  @DELETE("children/{childId}")
  Call<Void> delete(@Path("childId") String childId);

  @POST("children/{childId}/pairing-codes")
  Call<PairingCodeDto> pairingCode(@Path("childId") String childId);

  @DELETE("children/{childId}/device")
  Call<Void> unpair(@Path("childId") String childId);
}
