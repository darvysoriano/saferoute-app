package mx.saferoute.app.core.di;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.google.crypto.tink.Aead;
import com.google.crypto.tink.KeyTemplates;
import com.google.crypto.tink.RegistryConfiguration;
import com.google.crypto.tink.aead.AeadConfig;
import com.google.crypto.tink.integration.android.AndroidKeysetManager;
import java.io.IOException;
import java.security.GeneralSecurityException;
import androidx.room.Room;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import java.time.Clock;
import java.util.concurrent.Executors;
import javax.inject.Singleton;
import mx.saferoute.app.core.account.PushRegistration;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.core.auth.EncryptedKeyValueStore;
import mx.saferoute.app.core.auth.KeyValueStore;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.DashboardDao;
import mx.saferoute.app.core.data.DeviceEventDao;
import mx.saferoute.app.core.data.EventDao;
import mx.saferoute.app.core.data.RoomNameDirectory;
import mx.saferoute.app.core.data.SafeRouteDatabase;
import mx.saferoute.app.core.notifications.NameDirectory;
import mx.saferoute.app.core.notifications.PushTokenRegistrar;
import mx.saferoute.app.feature.children.data.ChildrenApi;
import mx.saferoute.app.feature.children.data.ChildrenRemote;
import mx.saferoute.app.feature.destinations.data.DestinationsApi;
import mx.saferoute.app.feature.destinations.data.DestinationsRemote;
import mx.saferoute.app.feature.family.data.FamilyApi;
import mx.saferoute.app.feature.family.data.FamilyRemote;
import mx.saferoute.app.feature.dashboard.data.DashboardApi;
import mx.saferoute.app.feature.dashboard.data.DashboardRemote;
import mx.saferoute.app.feature.events.data.HistoryApi;
import mx.saferoute.app.feature.events.data.HistoryRemote;
import mx.saferoute.app.feature.inbox.data.InboxApi;
import mx.saferoute.app.feature.inbox.data.InboxRemote;
import retrofit2.Retrofit;

/**
 * Room, sesión cifrada, reloj, hilos y fuentes remotas. SessionManager es la fuente del grupo
 * activo (CurrentFamilyGroup) y del token (AccessTokenProvider).
 */
@Module
@InstallIn(SingletonComponent.class)
public final class DataModule {

  private DataModule() {}

  @Provides
  @Singleton
  static SafeRouteDatabase database(@ApplicationContext Context context) {
    // Es una caché: ante un cambio de esquema se reconstruye en lugar de migrar.
    return Room.databaseBuilder(context, SafeRouteDatabase.class, SafeRouteDatabase.NAME)
        .fallbackToDestructiveMigration(true)
        .build();
  }

  @Provides
  static EventDao eventDao(SafeRouteDatabase database) {
    return database.eventDao();
  }

  @Provides
  static DashboardDao dashboardDao(SafeRouteDatabase database) {
    return database.dashboardDao();
  }

  @Provides
  static DeviceEventDao deviceEventDao(SafeRouteDatabase database) {
    return database.deviceEventDao();
  }

  @Provides
  @Singleton
  static NameDirectory nameDirectory(DashboardDao dao) {
    return new RoomNameDirectory(dao);
  }

  /** Zona del teléfono: define "hoy" en el panel y los días de los filtros. */
  @Provides
  static Clock clock() {
    return Clock.systemDefaultZone();
  }

  @Provides
  @Singleton
  static AppExecutors appExecutors() {
    Handler main = new Handler(Looper.getMainLooper());
    return new AppExecutors(Executors.newFixedThreadPool(3), main::post);
  }

  /** Sesión cifrada con Tink y una clave del Android Keystore (RNF-SEG-04). */
  @Provides
  @Singleton
  static KeyValueStore keyValueStore(@ApplicationContext Context context) {
    try {
      AeadConfig.register();
      Aead aead =
          new AndroidKeysetManager.Builder()
              .withSharedPref(context, "session_keyset", "saferoute_keys")
              .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
              .withMasterKeyUri("android-keystore://saferoute_session")
              .build()
              .getKeysetHandle()
              .getPrimitive(RegistryConfiguration.get(), Aead.class);
      return new EncryptedKeyValueStore(
          context.getSharedPreferences("saferoute_session", Context.MODE_PRIVATE), aead);
    } catch (GeneralSecurityException | IOException e) {
      throw new IllegalStateException("No se pudo preparar el almacén cifrado", e);
    }
  }

  @Provides
  static CurrentFamilyGroup currentFamilyGroup(SessionManager session) {
    return session;
  }

  @Provides
  static PushRegistration pushRegistration(PushTokenRegistrar registrar) {
    return registrar;
  }

  @Provides
  @Singleton
  static FamilyRemote familyRemote(Retrofit retrofit) {
    return FamilyRemote.of(retrofit.create(FamilyApi.class));
  }

  @Provides
  @Singleton
  static ChildrenRemote childrenRemote(Retrofit retrofit) {
    return ChildrenRemote.of(retrofit.create(ChildrenApi.class));
  }

  @Provides
  @Singleton
  static DestinationsRemote destinationsRemote(Retrofit retrofit) {
    return DestinationsRemote.of(retrofit.create(DestinationsApi.class));
  }

  @Provides
  @Singleton
  static DashboardRemote dashboardRemote(Retrofit retrofit) {
    return DashboardRemote.of(retrofit.create(DashboardApi.class));
  }

  @Provides
  @Singleton
  static HistoryRemote historyRemote(Retrofit retrofit) {
    return HistoryRemote.of(retrofit.create(HistoryApi.class));
  }

  @Provides
  @Singleton
  static InboxRemote inboxRemote(Retrofit retrofit) {
    return InboxRemote.of(retrofit.create(InboxApi.class));
  }
}
