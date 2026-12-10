package mx.saferoute.application.port;

import java.time.Instant;
import mx.saferoute.domain.model.session.WatchSessionId;

/**
 * Programa las tareas de una sesión en el Worker (SDD §4.7), en la transacción en curso. El
 * identificador de instancia es la sesión: programar dos veces la misma tarea no la duplica.
 */
public interface SessionTaskScheduler {

  void scheduleWindowOpened(WatchSessionId watchSessionId, Instant at);

  void scheduleArrivalDeadline(WatchSessionId watchSessionId, Instant at);

  void scheduleWindowClosed(WatchSessionId watchSessionId, Instant at);
}
