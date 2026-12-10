package mx.saferoute.application.validation;

import java.time.ZoneId;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Zonas horarias aceptadas: identificadores IANA de la base del JDK (p. ej. America/Mexico_City).
 * Un desfase fijo como -06:00 se rechaza porque dejaría de ser correcto al cambiar el horario de
 * verano (RF-028).
 */
public final class TimeZones {

  public static final int MAX_LENGTH = 50;

  private TimeZones() {}

  public static Optional<ZoneId> parse(@Nullable String timeZoneId) {
    if (timeZoneId == null
        || timeZoneId.length() > MAX_LENGTH
        || !ZoneId.getAvailableZoneIds().contains(timeZoneId)) {
      return Optional.empty();
    }
    return Optional.of(ZoneId.of(timeZoneId));
  }
}
