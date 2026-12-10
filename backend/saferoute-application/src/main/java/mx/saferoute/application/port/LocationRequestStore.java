package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.jspecify.annotations.Nullable;

/** Solicitudes de ubicación al dispositivo (tabla location_request; RF-044, RF-050). */
public interface LocationRequestStore {

  String VERIFICATION = "verification";

  /** Crea la solicitud pendiente y devuelve su identificador. */
  UUID create(ChildId childId, String reason, @Nullable WatchSessionId watchSessionId);

  /** Solicitud aún pendiente, o vacío si ya se respondió, venció o no existe. */
  Optional<PendingRequest> findPending(UUID locationRequestId);

  /** {@code pending → fulfilled}; falso si ya no estaba pendiente. */
  boolean markFulfilled(UUID locationRequestId, Instant at);

  /** {@code pending → timed_out}; falso si ya no estaba pendiente. */
  boolean markTimedOut(UUID locationRequestId, Instant at);

  record PendingRequest(
      UUID locationRequestId,
      ChildId childId,
      String reason,
      @Nullable WatchSessionId watchSessionId) {}
}
