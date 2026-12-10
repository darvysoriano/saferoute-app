package mx.saferoute.app.core.notifications;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Construye el texto del aviso (RF-038): menor, destino, tipo y hora real en la zona del destino.
 * Sin nombres en la caché, un texto genérico por tipo que invita a abrir el detalle (QA-NTF-02).
 */
public final class AlertTextBuilder {

  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
  static final String GENERIC_BODY = "Toca para ver el detalle.";
  static final String UNVERIFIED_SUFFIX = " (ubicación sin verificar)";

  private final NameDirectory names;
  private final ZoneId deviceZone;

  public AlertTextBuilder(NameDirectory names, ZoneId deviceZone) {
    this.names = names;
    this.deviceZone = deviceZone;
  }

  public AlertText build(AlertMessage message) {
    String child = names.childName(message.childId());
    String destination =
        message.destinationId() == null ? null : names.destinationName(message.destinationId());
    String time = TIME.format(message.occurredAt().atZone(zone(message.destinationId())));
    boolean needsDestination = message.kind().titleTemplate().contains("%2$s");
    if (child == null || (needsDestination && destination == null)) {
      return new AlertText(message.kind().genericTitle(), time + " · " + GENERIC_BODY);
    }
    String title = String.format(Locale.ROOT, message.kind().titleTemplate(), child, destination);
    String body = time + (message.isLocationUnverified() ? UNVERIFIED_SUFFIX : "");
    if (message.kind() == AlertKind.DEPARTURE) {
      body += ". Toca para ver su ubicación.";
    }
    return new AlertText(title, body);
  }

  private ZoneId zone(@Nullable String destinationId) {
    ZoneId zone = destinationId == null ? null : names.destinationZone(destinationId);
    return zone == null ? deviceZone : zone;
  }
}
