package mx.saferoute.app.core.network;

import java.io.IOException;
import mx.saferoute.app.core.auth.AccessTokenProvider;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Agrega el token de acceso del tutor a cada petición (SDD §7.1). */
public final class AuthInterceptor implements Interceptor {

  private final AccessTokenProvider tokens;

  public AuthInterceptor(AccessTokenProvider tokens) {
    this.tokens = tokens;
  }

  @Override
  public Response intercept(Chain chain) throws IOException {
    String accessToken = tokens.currentAccessToken();
    Request request = chain.request();
    if (accessToken == null) {
      return chain.proceed(request);
    }
    return chain.proceed(
        request.newBuilder().header("Authorization", "Bearer " + accessToken).build());
  }
}
