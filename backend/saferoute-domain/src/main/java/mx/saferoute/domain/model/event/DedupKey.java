package mx.saferoute.domain.model.event;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.model.session.WatchSessionId;

/**
 * Clave que impide registrar dos veces el mismo hecho (uq_safety_event_dedup_key, RF-031, RF-037).
 */
public record DedupKey(String value) {

  public static final int MAX_LENGTH = 500;

  public DedupKey {
    Objects.requireNonNull(value, "value");
    if (value.isBlank() || value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException("Clave de deduplicación inválida");
    }
  }

  /**
   * Hechos que ocurren a lo sumo una vez por sesión. La llegada y la llegada tardía comparten
   * clave: es la misma primera llegada (RF-031).
   */
  public static DedupKey oncePerSession(SafetyEventType type, WatchSessionId watchSessionId) {
    SafetyEventType family = type == SafetyEventType.LATE_ARRIVAL ? SafetyEventType.ARRIVAL : type;
    return new DedupKey(family.name() + ":" + watchSessionId.value());
  }

  /**
   * Hechos que pueden repetirse, identificados por su origen (evento del dispositivo, solicitud).
   */
  public static DedupKey perSource(SafetyEventType type, UUID sourceId) {
    return new DedupKey(type.name() + ":" + sourceId);
  }
}
