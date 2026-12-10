package mx.saferoute.app.core.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Canales CRITICAL, WARNING e INFO (SDD §10.2). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class NotificationChannelsTest {

  @Test
  public void create_registraLosTresCanalesConSuImportancia() {
    Context context = ApplicationProvider.getApplicationContext();
    NotificationChannels.create(context);
    NotificationManager manager = context.getSystemService(NotificationManager.class);

    NotificationChannel critical = manager.getNotificationChannel("critical");
    NotificationChannel warning = manager.getNotificationChannel("warning");
    NotificationChannel info = manager.getNotificationChannel("info");

    assertEquals(NotificationManager.IMPORTANCE_HIGH, critical.getImportance());
    assertTrue(critical.canBypassDnd());
    assertEquals(NotificationManager.IMPORTANCE_HIGH, warning.getImportance());
    assertFalse(warning.canBypassDnd());
    assertEquals(NotificationManager.IMPORTANCE_DEFAULT, info.getImportance());
  }
}
