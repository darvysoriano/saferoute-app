package mx.saferoute.app.core.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.time.ZoneId;
import org.junit.Test;
import org.jspecify.annotations.Nullable;

/** Texto del aviso (RF-038): QA-NTF-01 con caché y QA-NTF-02 sin caché. */
public class AlertTextBuilderTest {

  private static final NameDirectory CACHE =
      new NameDirectory() {
        @Override
        public @Nullable String childName(String childId) {
          return "Sofía";
        }

        @Override
        public @Nullable String destinationName(String destinationId) {
          return "Escuela";
        }

        @Override
        public @Nullable ZoneId destinationZone(String destinationId) {
          return ZoneId.of("America/Mexico_City");
        }
      };

  private static AlertMessage message(String type, String priority) {
    return AlertMessage.parse(AlertMessageTest.data(type, priority));
  }

  /** QA-NTF-01: "Sofía llegó a Escuela · 07:21" con la hora en la zona del destino. */
  @Test
  public void build_conCache_incluyeMenorDestinoTipoYHoraLocal() {
    AlertText text = new AlertTextBuilder(CACHE, ZoneId.of("UTC")).build(message("ARRIVAL", "NORMAL"));

    assertEquals("Sofía llegó a Escuela", text.title());
    assertEquals("07:21", text.body());
  }

  @Test
  public void build_salidaYPermiso_textosDelSdd() {
    AlertTextBuilder builder = new AlertTextBuilder(CACHE, ZoneId.of("UTC"));

    assertEquals("Sofía salió de Escuela", builder.build(message("DEPARTURE", "HIGH")).title());
    assertEquals("07:21. Toca para ver su ubicación.", builder.build(message("DEPARTURE", "HIGH")).body());
    assertEquals(
        "SafeRoute no puede ver la ubicación de Sofía",
        builder.build(message("PERMISSION_REVOKED", "HIGH")).title());
    assertEquals("El teléfono de Sofía no responde", builder.build(message("DEVICE_OFFLINE", "NORMAL")).title());
  }

  /** QA-NTF-02: sin caché, texto genérico y sin nombres. */
  @Test
  public void build_sinCache_usaTextoGenericoConLaHoraDelTelefono() {
    AlertText text = new AlertTextBuilder(NameDirectory.EMPTY, ZoneId.of("UTC")).build(message("NO_ARRIVAL", "HIGH"));

    assertEquals("Sin llegada al destino", text.title());
    assertEquals("13:21 · " + AlertTextBuilder.GENERIC_BODY, text.body());
    assertFalse(text.title().contains("Sofía"));
  }

  @Test
  public void build_ubicacionSimulada_loIndica() {
    java.util.Map<String, String> data = AlertMessageTest.data("ARRIVAL", "NORMAL");
    data.put("isLocationUnverified", "true");

    AlertText text = new AlertTextBuilder(CACHE, ZoneId.of("UTC")).build(AlertMessage.parse(data));

    assertEquals("07:21" + AlertTextBuilder.UNVERIFIED_SUFFIX, text.body());
  }
}
