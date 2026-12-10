package mx.saferoute.app.core.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/** Contrato del mensaje de datos con NotificationService del backend (SDD §10.1). */
public class AlertMessageTest {

  static Map<String, String> data(String type, String priority) {
    Map<String, String> data = new HashMap<>();
    data.put("kind", "SAFETY_EVENT");
    data.put("type", type);
    data.put("notificationId", "0192f3c1-0000-7000-8000-000000000001");
    data.put("safetyEventId", "0192f3c1-0000-7000-8000-000000000002");
    data.put("childId", "0192f3c1-0000-7000-8000-000000000003");
    data.put("destinationId", "0192f3c1-0000-7000-8000-000000000004");
    data.put("occurredAt", "2026-11-09T13:21:44Z");
    data.put("priority", priority);
    data.put("isLocationUnverified", "false");
    return data;
  }

  @Test
  public void parse_mensajeCompleto_leeTodosLosCampos() {
    AlertMessage message = AlertMessage.parse(data("DEPARTURE", "HIGH"));

    assertEquals(AlertKind.DEPARTURE, message.kind());
    assertEquals(Instant.parse("2026-11-09T13:21:44Z"), message.occurredAt());
    assertTrue(message.isHighPriority());
    assertFalse(message.isLocationUnverified());
    assertEquals(AlertChannel.CRITICAL, message.channel());
  }

  @Test
  public void parse_otroTipoDeMensajeOTipoDesconocido_esNulo() {
    Map<String, String> other = data("ARRIVAL", "NORMAL");
    other.put("kind", "CONFIG_CHANGED");

    assertNull(AlertMessage.parse(other));
    assertNull(AlertMessage.parse(data("TELEPORT", "NORMAL")));
  }

  @Test
  public void parse_faltaUnCampoOHoraInvalida_esNulo() {
    Map<String, String> withoutChild = data("ARRIVAL", "NORMAL");
    withoutChild.remove("childId");
    Map<String, String> badTime = data("ARRIVAL", "NORMAL");
    badTime.put("occurredAt", "ayer");

    assertNull(AlertMessage.parse(withoutChild));
    assertNull(AlertMessage.parse(badTime));
  }
}
