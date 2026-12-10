package mx.saferoute.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.os.Build;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprueba el nivel de API con el que corre la matriz de versiones (-ProbolectricSdk=34|35|36,
 * DEPLOYMENT_GUIDE §6): sin esto, una configuración ignorada pasaría en silencio con el nivel
 * predeterminado.
 */
@RunWith(RobolectricTestRunner.class)
public class RobolectricSdkTest {

  @Test
  public void nivelDeApi_esElSolicitado() throws IOException {
    Properties properties = new Properties();
    try (InputStream in = getClass().getClassLoader().getResourceAsStream("robolectric.properties")) {
      if (in != null) {
        properties.load(in);
      }
    }
    String requested = properties.getProperty("sdk");
    if (requested == null) {
      assertTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE);
    } else {
      assertEquals(Integer.parseInt(requested.trim()), Build.VERSION.SDK_INT);
    }
    System.out.println("robolectric-sdk=" + Build.VERSION.SDK_INT);
  }
}
