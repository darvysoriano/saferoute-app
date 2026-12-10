package mx.saferoute.app.feature.inbox.data;

import mx.saferoute.app.feature.inbox.data.InboxDtos.InboxDto;
import org.jspecify.annotations.Nullable;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Bandeja del tutor (SDD §7.6; RF-038 a RF-040). */
public interface InboxApi {

  @GET("me/notifications")
  Call<InboxDto> inbox(@Query("cursor") @Nullable String cursor, @Query("limit") int limit);

  @POST("me/notifications/{notificationId}/read")
  Call<Void> markRead(@Path("notificationId") String notificationId);
}
