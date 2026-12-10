package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.LocationRequestStore;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.jspecify.annotations.Nullable;

/** Solicitudes de ubicación sobre la tabla location_request (RF-044). */
public final class JpaLocationRequestStore implements LocationRequestStore {

  private final EntityManager entityManager;

  public JpaLocationRequestStore(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public UUID create(ChildId childId, String reason, @Nullable WatchSessionId watchSessionId) {
    return (UUID)
        entityManager
            .createNativeQuery(
                "INSERT INTO location_request (child_id, reason, watch_session_id)"
                    + " VALUES (:childId, :reason, CAST(:sessionId AS uuid))"
                    + " RETURNING location_request_id")
            .setParameter("childId", childId.value())
            .setParameter("reason", reason)
            .setParameter(
                "sessionId", watchSessionId == null ? null : watchSessionId.value().toString())
            .getSingleResult();
  }

  @Override
  public Optional<PendingRequest> findPending(UUID locationRequestId) {
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT child_id, reason, watch_session_id FROM location_request"
                    + " WHERE location_request_id = :id AND status = 'pending' AND is_active")
            .setParameter("id", locationRequestId)
            .getResultList();
    return rows.stream()
        .map(row -> (Object[]) row)
        .map(columns ->
            new PendingRequest(
                locationRequestId,
                new ChildId((UUID) columns[0]),
                (String) columns[1],
                columns[2] == null ? null : new WatchSessionId((UUID) columns[2])))
        .findFirst();
  }

  @Override
  public boolean markFulfilled(UUID locationRequestId, Instant at) {
    return transition(locationRequestId, "fulfilled", at);
  }

  @Override
  public boolean markTimedOut(UUID locationRequestId, Instant at) {
    return transition(locationRequestId, "timed_out", at);
  }

  /** Solo desde pending: la respuesta y el vencimiento no se pisan (concurrencia por fila). */
  private boolean transition(UUID locationRequestId, String status, Instant at) {
    return entityManager
            .createNativeQuery(
                "UPDATE location_request SET status = :status,"
                    + " responded_at = CASE WHEN :status = 'fulfilled' THEN CAST(:at AS timestamptz) END,"
                    + " updated_at = now()"
                    + " WHERE location_request_id = :id AND status = 'pending'")
            .setParameter("status", status)
            .setParameter("at", at.toString())
            .setParameter("id", locationRequestId)
            .executeUpdate()
        == 1;
  }
}
