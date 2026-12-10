package mx.saferoute.app.feature.childmode.data;

import mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatResponse;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.LocationRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairResponse;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.RefreshRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.TokensDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Endpoints del dispositivo del menor (SDD §7.8; RF-015, RF-027, RF-030 a RF-036, RF-040 a RF-044). */
public interface ChildModeApi {

  @POST("device/pair")
  Call<PairResponse> pair(@Body PairRequest request);

  @POST("device/token/refresh")
  Call<TokensDto> refresh(@Body RefreshRequest request);

  @POST("device/heartbeat")
  Call<HeartbeatResponse> heartbeat(@Body HeartbeatRequest request);

  @GET("device/geofences")
  Call<ChildModeDtos.GeofencesDto> geofences();

  @POST("device/events")
  Call<ChildModeDtos.EventsResponse> events(@Body ChildModeDtos.EventsRequest request);

  @POST("device/locations")
  Call<Void> location(@Body LocationRequest request);

  @PUT("device/push-token/{token}")
  Call<Void> pushToken(@Path("token") String token);
}
