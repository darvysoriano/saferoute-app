package mx.saferoute.app.core.di;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;
import mx.saferoute.app.BuildConfig;
import mx.saferoute.app.feature.auth.data.CredentialManagerGoogleIdTokenSource;
import mx.saferoute.app.feature.auth.data.GoogleIdTokenSource;

/** Inicio de sesión con Google (RF-002) mediante Credential Manager. */
@Module
@InstallIn(SingletonComponent.class)
public final class AuthModule {

  private AuthModule() {}

  @Provides
  @Singleton
  static GoogleIdTokenSource googleIdTokenSource() {
    return new CredentialManagerGoogleIdTokenSource(BuildConfig.GOOGLE_SERVER_CLIENT_ID);
  }
}
