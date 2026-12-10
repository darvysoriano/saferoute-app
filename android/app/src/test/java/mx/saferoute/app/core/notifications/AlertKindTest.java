package mx.saferoute.app.core.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Canal de cada tipo y ajuste por la prioridad del tutor (SDD §10.2, RF-054). */
public class AlertKindTest {

  @Test
  public void channelFor_prioridadPorDefecto_usaElCanalDelTipo() {
    assertEquals(AlertChannel.CRITICAL, AlertKind.DEPARTURE.channelFor(true));
    assertEquals(AlertChannel.CRITICAL, AlertKind.NO_ARRIVAL.channelFor(true));
    assertEquals(AlertChannel.CRITICAL, AlertKind.PERMISSION_REVOKED.channelFor(true));
    assertEquals(AlertChannel.WARNING, AlertKind.LATE_ARRIVAL.channelFor(false));
    assertEquals(AlertChannel.WARNING, AlertKind.DEVICE_OFFLINE.channelFor(false));
    assertEquals(AlertChannel.INFO, AlertKind.ARRIVAL.channelFor(false));
    assertEquals(AlertChannel.INFO, AlertKind.RETURN.channelFor(false));
    assertEquals(AlertChannel.INFO, AlertKind.DEVICE_RECONNECTED.channelFor(false));
    assertEquals(AlertChannel.INFO, AlertKind.BATTERY_LOW.channelFor(false));
  }

  /** QA-NTF-07: una salida sin prioridad va a WARNING; una llegada marcada prioritaria, a CRITICAL. */
  @Test
  public void channelFor_prioridadCambiadaPorElTutor_ajustaElCanal() {
    assertEquals(AlertChannel.WARNING, AlertKind.DEPARTURE.channelFor(false));
    assertEquals(AlertChannel.CRITICAL, AlertKind.ARRIVAL.channelFor(true));
  }

  @Test
  public void from_tipoDesconocidoONulo_esNulo() {
    assertNull(AlertKind.from("TELEPORT"));
    assertNull(AlertKind.from(null));
    assertEquals(AlertKind.BATTERY_LOW, AlertKind.from("BATTERY_LOW"));
  }
}
