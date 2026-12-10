package mx.saferoute.app;

import static org.junit.Assert.assertNotNull;

import android.app.NotificationManager;
import androidx.test.core.app.ApplicationProvider;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Arranque de la aplicación: canales de notificación. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class SafeRouteApplicationTest {

  @Test
  public void canales_seCreanAlArrancar() {
    android.content.Context context = ApplicationProvider.getApplicationContext();
    mx.saferoute.app.core.notifications.NotificationChannels.create(context);
    assertNotNull(context.getSystemService(NotificationManager.class).getNotificationChannel("critical"));
  }
}
