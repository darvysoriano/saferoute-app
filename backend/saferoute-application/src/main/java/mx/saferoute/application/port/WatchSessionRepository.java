package mx.saferoute.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionId;

/** Persistencia del agregado WatchSession (tabla watch_session). */
public interface WatchSessionRepository {

  Optional<WatchSession> findById(WatchSessionId watchSessionId);

  /** Menor de la sesión, sin cargar el agregado: sirve para tomar el bloqueo antes de leerla. */
  Optional<ChildId> findChildId(WatchSessionId watchSessionId);

  /**
   * Sesión del menor para el destino cuya ventana contiene el instante, en cualquier estado; si
   * hubiera varias, primero las abiertas.
   */
  Optional<WatchSession> findContaining(ChildId childId, DestinationId destinationId, Instant at);

  /** Sesiones abiertas del menor (awaiting, overdue, present, away). */
  List<WatchSession> findOpenByChild(ChildId childId);

  /** Próxima sesión programada del menor que empieza después de {@code after} (panel, RF-043). */
  Optional<WatchSession> findNextScheduledByChild(ChildId childId, Instant after);

  /** Todas las sesiones abiertas, para detectar dispositivos en silencio (RF-041). */
  List<WatchSession> findOpen();

  /** Sesiones del destino que no terminaron: programadas o abiertas. */
  List<WatchSession> findUnfinishedByDestination(DestinationId destinationId);

  /**
   * Inserta la sesión si no existe otra para el mismo horario, menor y fecha
   * (uq_watch_session_schedule_child_date). Devuelve si la insertó.
   */
  boolean insertIfAbsent(WatchSession session);

  void save(WatchSession session);

  /**
   * Borra una sesión que nunca se abrió ({@code scheduled}): no tiene eventos que conservar y su
   * fila liberaría la fecha para volver a materializarla al reanudar el destino.
   */
  void delete(WatchSession session);
}
