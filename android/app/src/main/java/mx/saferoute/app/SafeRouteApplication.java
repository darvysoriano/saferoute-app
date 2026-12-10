package mx.saferoute.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorkerFactory;
import androidx.work.Configuration;
import dagger.hilt.android.HiltAndroidApp;
import javax.inject.Inject;
import mx.saferoute.app.core.notifications.NotificationChannels;

/**
 * Clase de aplicación: raíz del grafo de Hilt. Crea los canales de notificación y entrega a
 * WorkManager la fábrica de Hilt para los workers con inyección.
 */
@HiltAndroidApp
public class SafeRouteApplication extends Application implements Configuration.Provider {

  @Inject HiltWorkerFactory workerFactory;
  @Inject dagger.Lazy<mx.saferoute.app.core.auth.SessionManager> session;
  @Inject mx.saferoute.app.core.data.AppExecutors executors;

  @Override
  public void onCreate() {
    super.onCreate();
    NotificationChannels.create(this);
    // El almacén cifrado abre la clave del Android Keystore (cientos de ms en algunos equipos): se
    // prepara en segundo plano para no bloquear el primer cuadro de MainActivity (ANR).
    executors.io().execute(() -> session.get().session());
  }

  @NonNull
  @Override
  public Configuration getWorkManagerConfiguration() {
    return new Configuration.Builder().setWorkerFactory(workerFactory).build();
  }
}
