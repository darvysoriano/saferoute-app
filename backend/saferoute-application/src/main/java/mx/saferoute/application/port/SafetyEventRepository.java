package mx.saferoute.application.port;

import java.util.Optional;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventId;

/** Persistencia de los eventos de seguridad (tabla safety_event). */
public interface SafetyEventRepository {

  /**
   * Inserta el evento si no existe otro con su clave de deduplicación (uq_safety_event_dedup_key,
   * RF-031, RF-037). Devuelve si lo insertó: si no, el hecho ya estaba registrado.
   */
  boolean insertIfAbsent(SafetyEvent event);

  Optional<SafetyEvent> findById(SafetyEventId safetyEventId);
}
