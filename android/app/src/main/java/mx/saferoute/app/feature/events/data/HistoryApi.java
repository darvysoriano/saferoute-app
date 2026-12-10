package mx.saferoute.app.feature.events.data;

import java.util.List;
import org.jspecify.annotations.Nullable;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Historial del grupo (RF-052; SDD §7.7). Retrofit omite los parámetros nulos. */
public interface HistoryApi {

  @GET("family-groups/{familyGroupId}/events")
  Call<HistoryDto> events(
      @Path("familyGroupId") String familyGroupId,
      @Query("childId") @Nullable String childId,
      @Query("destinationId") @Nullable String destinationId,
      @Query("type") List<String> types,
      @Query("from") @Nullable String from,
      @Query("to") @Nullable String to,
      @Query("sort") String sort,
      @Query("cursor") @Nullable String cursor,
      @Query("limit") int limit);
}
