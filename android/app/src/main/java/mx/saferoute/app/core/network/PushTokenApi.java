package mx.saferoute.app.core.network;

import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Tokens FCM del tutor (SDD §7.3, §10.5); contrato en docs/api/openapi.yaml. */
public interface PushTokenApi {

  @PUT("me/push-tokens/{token}")
  Call<Void> register(@Path("token") String token);

  @DELETE("me/push-tokens/{token}")
  Call<Void> unregister(@Path("token") String token);
}
