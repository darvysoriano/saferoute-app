package mx.saferoute.app.core.di;

import android.content.Context;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import javax.inject.Singleton;
import mx.saferoute.app.core.network.AuthInterceptor;
import mx.saferoute.app.core.network.RetryInterceptor;
import mx.saferoute.app.core.network.TokenAuthenticator;
import mx.saferoute.app.feature.childmode.data.ChildModeApi;
import mx.saferoute.app.feature.childmode.data.ChildModeRemote;
import mx.saferoute.app.feature.childmode.data.DeviceSessionStore;
import mx.saferoute.app.feature.childmode.data.DeviceTokenRefresher;
import mx.saferoute.app.feature.childmode.data.FusedLocationSource;
import mx.saferoute.app.feature.childmode.data.LocationSource;
import okhttp3.OkHttpClient;

/**
 * Red del modo menor: un cliente con el token del dispositivo que lo renueva ante un 401
 * (DeviceTokenRefresher sobre el cliente sin token, para no formar un ciclo) y la fuente de
 * ubicación y las geocercas de Google Play Services.
 */
@Module
@InstallIn(SingletonComponent.class)
public final class ChildModeModule {

  private ChildModeModule() {}

  @Provides
  @Singleton
  static ChildModeRemote childModeRemote(DeviceSessionStore session, Clock clock) {
    OkHttpClient anonymous =
        new OkHttpClient.Builder()
            .callTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(new RetryInterceptor())
            .build();
    ChildModeApi plainApi = NetworkModule.build(anonymous).create(ChildModeApi.class);
    OkHttpClient device =
        anonymous.newBuilder()
            .addInterceptor(new AuthInterceptor(session))
            .authenticator(new TokenAuthenticator(session, new DeviceTokenRefresher(plainApi, clock)))
            .build();
    return ChildModeRemote.of(plainApi, NetworkModule.build(device).create(ChildModeApi.class));
  }

  @Provides
  @Singleton
  static LocationSource locationSource(@ApplicationContext Context context) {
    return new FusedLocationSource(context);
  }

  /** Geocercas de Google Play Services (RF-027, RF-030, RF-032). */
  @Provides
  @Singleton
  static mx.saferoute.app.feature.childmode.data.GeofenceRegistrar geofenceRegistrar(
      @ApplicationContext Context context) {
    return new mx.saferoute.app.feature.childmode.data.PlayGeofenceRegistrar(context);
  }
}
