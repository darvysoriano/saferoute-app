package mx.saferoute.app.feature.dashboard.data;

import java.util.List;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DashboardDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DestinationDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.StatisticsDto;
import org.jspecify.annotations.Nullable;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Panel, estadísticas y destinos del grupo (SDD §7.7; contrato en docs/api/openapi.yaml). */
public interface DashboardApi {

  @GET("family-groups/{familyGroupId}/dashboard")
  Call<DashboardDto> dashboard(
      @Path("familyGroupId") String familyGroupId, @Query("timeZone") String timeZone);

  /** Retrofit omite los parámetros nulos. */
  @GET("family-groups/{familyGroupId}/statistics")
  Call<StatisticsDto> statistics(
      @Path("familyGroupId") String familyGroupId,
      @Query("period") String period,
      @Query("timeZone") String timeZone,
      @Query("childId") @Nullable String childId,
      @Query("destinationId") @Nullable String destinationId);

  @GET("family-groups/{familyGroupId}/destinations")
  Call<List<DestinationDto>> destinations(@Path("familyGroupId") String familyGroupId);
}
