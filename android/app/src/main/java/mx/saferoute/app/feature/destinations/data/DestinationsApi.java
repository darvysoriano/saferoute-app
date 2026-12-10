package mx.saferoute.app.feature.destinations.data;

import java.util.List;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.DestinationDto;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.DestinationRequest;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.StatusRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Destinos (SDD §7.6; RF-020 a RF-028). */
public interface DestinationsApi {

  @GET("family-groups/{familyGroupId}/destinations")
  Call<List<DestinationDto>> destinations(@Path("familyGroupId") String familyGroupId);

  @POST("family-groups/{familyGroupId}/destinations")
  Call<DestinationDto> create(
      @Path("familyGroupId") String familyGroupId, @Body DestinationRequest request);

  @PUT("destinations/{destinationId}")
  Call<DestinationDto> update(
      @Path("destinationId") String destinationId, @Body DestinationRequest request);

  @PATCH("destinations/{destinationId}/status")
  Call<DestinationDto> status(
      @Path("destinationId") String destinationId, @Body StatusRequest request);

  @DELETE("destinations/{destinationId}")
  Call<Void> delete(@Path("destinationId") String destinationId);
}
