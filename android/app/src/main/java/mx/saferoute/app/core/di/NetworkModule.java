package mx.saferoute.app.core.di;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import java.util.concurrent.TimeUnit;
import javax.inject.Named;
import javax.inject.Singleton;
import mx.saferoute.app.BuildConfig;
import mx.saferoute.app.core.account.AccountApi;
import mx.saferoute.app.core.account.AccountRemote;
import mx.saferoute.app.core.account.AccountRepository;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.network.AuthInterceptor;
import mx.saferoute.app.core.network.PushTokenApi;
import mx.saferoute.app.core.network.RetryInterceptor;
import mx.saferoute.app.core.network.TokenAuthenticator;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.moshi.MoshiConverterFactory;

/**
 * Clientes HTTP. El cliente principal agrega el token (AuthInterceptor) y lo renueva ante un 401
 * (TokenAuthenticator). La cuenta usa un cliente aparte, sin renovación, para que /auth/refresh no
 * se llame a sí mismo.
 */
@Module
@InstallIn(SingletonComponent.class)
public final class NetworkModule {

  static final String PLAIN = "plain";

  private NetworkModule() {}

  @Provides
  @Singleton
  @Named(PLAIN)
  static OkHttpClient plainClient(SessionManager session) {
    return new OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(new AuthInterceptor(session))
        .addInterceptor(new RetryInterceptor())
        .build();
  }

  @Provides
  @Singleton
  static OkHttpClient okHttpClient(@Named(PLAIN) OkHttpClient plain, SessionManager session, AccountRepository account) {
    return plain.newBuilder().authenticator(new TokenAuthenticator(session, account)).build();
  }

  @Provides
  @Singleton
  static Retrofit retrofit(OkHttpClient client) {
    return build(client);
  }

  @Provides
  @Singleton
  static AccountRemote accountRemote(@Named(PLAIN) OkHttpClient plain) {
    return AccountRemote.of(build(plain).create(AccountApi.class));
  }

  @Provides
  @Singleton
  static PushTokenApi pushTokenApi(Retrofit retrofit) {
    return retrofit.create(PushTokenApi.class);
  }

  static Retrofit build(OkHttpClient client) {
    return new Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create())
        .build();
  }
}
