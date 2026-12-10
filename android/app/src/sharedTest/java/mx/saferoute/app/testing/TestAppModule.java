package mx.saferoute.app.testing;

import android.content.Context;
import androidx.room.Room;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import dagger.hilt.testing.TestInstallIn;
import java.time.Clock;
import javax.inject.Singleton;
import mx.saferoute.app.core.account.AccountRemote;
import mx.saferoute.app.core.account.PushRegistration;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.core.auth.KeyValueStore;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.DashboardDao;
import mx.saferoute.app.core.data.EventDao;
import mx.saferoute.app.core.data.RoomNameDirectory;
import mx.saferoute.app.core.data.SafeRouteDatabase;
import mx.saferoute.app.core.di.ChildModeModule;
import mx.saferoute.app.core.di.DataModule;
import mx.saferoute.app.core.di.NetworkModule;
import mx.saferoute.app.core.network.PushTokenApi;
import mx.saferoute.app.core.notifications.NameDirectory;
import mx.saferoute.app.feature.children.data.ChildrenRemote;
import mx.saferoute.app.feature.dashboard.data.DashboardRemote;
import mx.saferoute.app.feature.destinations.data.DestinationsRemote;
import mx.saferoute.app.feature.events.data.HistoryRemote;
import mx.saferoute.app.feature.family.data.FamilyRemote;
import retrofit2.Retrofit;

/**
 * Reemplaza los módulos de red y datos en las pruebas con Hilt: Room en memoria, sesión en memoria,
 * ejecutores directos y las fuentes remotas de {@link FakeBackend}. Cada prueba asigna {@link
 * #backend} antes de crear el componente. Se comparte entre las pruebas JVM (Robolectric) y las
 * instrumentadas (Espresso) desde {@code src/sharedTest}.
 */
@Module
@TestInstallIn(components = SingletonComponent.class, replaces = {DataModule.class, NetworkModule.class, ChildModeModule.class, mx.saferoute.app.core.di.AuthModule.class})
public final class TestAppModule {

  public static FakeBackend backend = new FakeBackend();

  /** Sábado 14 de noviembre de 2026, 12:00 en Ciudad de México. */
  public static final Clock CLOCK =
      Clock.fixed(java.time.Instant.parse("2026-11-14T18:00:00Z"), java.time.ZoneId.of("America/Mexico_City"));

  private TestAppModule() {}

  @Provides
  @Singleton
  static SafeRouteDatabase database(@ApplicationContext Context context) {
    return Room.inMemoryDatabaseBuilder(context, SafeRouteDatabase.class).allowMainThreadQueries().build();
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
  static mx.saferoute.app.core.data.DeviceEventDao deviceEventDao(SafeRouteDatabase database) {
    return database.deviceEventDao();
  }

  @Provides
  static NameDirectory nameDirectory(DashboardDao dao) {
    return new RoomNameDirectory(dao);
  }

  @Provides
  static Clock clock() {
    return CLOCK;
  }

  @Provides
  @Singleton
  static AppExecutors executors() {
    return AppExecutors.direct();
  }

  @Provides
  @Singleton
  static KeyValueStore keyValueStore() {
    return new InMemoryKeyValueStore();
  }

  @Provides
  static CurrentFamilyGroup currentFamilyGroup(SessionManager session) {
    return session;
  }

  @Provides
  static PushRegistration pushRegistration() {
    return PushRegistration.NONE;
  }

  @Provides
  static AccountRemote accountRemote() {
    return backend.account;
  }

  @Provides
  static FamilyRemote familyRemote() {
    return backend.family;
  }

  @Provides
  static ChildrenRemote childrenRemote() {
    return backend.childrenRemote;
  }

  @Provides
  static DestinationsRemote destinationsRemote() {
    return backend.destinationsRemote;
  }

  @Provides
  static DashboardRemote dashboardRemote() {
    return backend.dashboard;
  }

  @Provides
  static HistoryRemote historyRemote() {
    return backend.history;
  }

  @Provides
  static mx.saferoute.app.feature.childmode.data.ChildModeRemote childModeRemote() {
    return backend.childMode;
  }

  @Provides
  static mx.saferoute.app.feature.childmode.data.LocationSource locationSource() {
    return () -> backend.location;
  }

  @Provides
  static mx.saferoute.app.feature.inbox.data.InboxRemote inboxRemote() {
    return backend.inbox;
  }

  /** Geocercas en memoria: registra lo que la app pediría a Play Services. */
  @Provides
  static mx.saferoute.app.feature.childmode.data.GeofenceRegistrar geofenceRegistrar() {
    return backend.geofences;
  }

  /** Google en el emulador o Robolectric: devuelve el token de prueba sin Credential Manager. */
  @Provides
  static mx.saferoute.app.feature.auth.data.GoogleIdTokenSource googleIdTokenSource() {
    return new mx.saferoute.app.feature.auth.data.GoogleIdTokenSource() {
      @Override
      public boolean isAvailable() {
        return true;
      }

      @Override
      public void request(android.app.Activity activity, Callback callback) {
        if (backend.googleCancelled) {
          callback.onError(true);
        } else {
          callback.onToken(FakeBackend.GOOGLE_ID_TOKEN);
        }
      }
    };
  }

  @Provides
  @Singleton
  static PushTokenApi pushTokenApi() {
    // Nunca se llama: los avisos push no forman parte de estas pruebas.
    return new Retrofit.Builder().baseUrl("http://localhost/").build().create(PushTokenApi.class);
  }
}
