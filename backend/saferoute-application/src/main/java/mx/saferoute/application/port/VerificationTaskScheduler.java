package mx.saferoute.application.port;

import java.time.Instant;
import java.util.UUID;
import mx.saferoute.domain.model.session.WatchSessionId;

/** Tareas del ciclo de verificación (SDD §4.7, §9.2); programar dos veces no duplica. */
public interface VerificationTaskScheduler {

  void scheduleVerificationDue(WatchSessionId watchSessionId, int cycle, Instant at);

  void scheduleVerificationTimeout(
      WatchSessionId watchSessionId, int cycle, UUID locationRequestId, Instant at);

  void scheduleDepartureConfirmation(WatchSessionId watchSessionId, Instant at);
}
