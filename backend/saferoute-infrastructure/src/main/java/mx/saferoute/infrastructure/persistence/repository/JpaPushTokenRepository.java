package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import mx.saferoute.application.port.PushTokenRepository;
import mx.saferoute.domain.model.guardian.GuardianId;

/**
 * Tokens FCM sobre la tabla guardian_push_token (único por token). Registrar uno existente lo
 * renueva y lo reactiva, aunque estuviera a nombre de otro tutor: es el mismo teléfono.
 */
public final class JpaPushTokenRepository implements PushTokenRepository {

  private final EntityManager entityManager;

  public JpaPushTokenRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public void register(GuardianId guardianId, String token, Instant now) {
    entityManager
        .createNativeQuery(
            "INSERT INTO guardian_push_token (guardian_id, token, last_registered_at)"
                + " VALUES (:guardianId, :token, :now)"
                + " ON CONFLICT ON CONSTRAINT uq_guardian_push_token_token DO UPDATE"
                + " SET guardian_id = EXCLUDED.guardian_id,"
                + " last_registered_at = EXCLUDED.last_registered_at, invalidated_at = NULL,"
                + " is_active = true")
        .setParameter("guardianId", guardianId.value())
        .setParameter("token", token)
        .setParameter("now", now)
        .executeUpdate();
  }

  @Override
  public void unregister(GuardianId guardianId, String token) {
    entityManager
        .createNativeQuery(
            "DELETE FROM guardian_push_token WHERE token = :token AND guardian_id = :guardianId")
        .setParameter("token", token)
        .setParameter("guardianId", guardianId.value())
        .executeUpdate();
  }

  @Override
  public List<String> findActive(GuardianId guardianId) {
    return entityManager
        .createNativeQuery(
            "SELECT token FROM guardian_push_token WHERE guardian_id = :guardianId"
                + " AND invalidated_at IS NULL AND is_active ORDER BY last_registered_at DESC",
            String.class)
        .setParameter("guardianId", guardianId.value())
        .getResultList()
        .stream()
        .map(String.class::cast)
        .toList();
  }

  @Override
  public void invalidate(String token, Instant now) {
    entityManager
        .createNativeQuery(
            "UPDATE guardian_push_token SET invalidated_at = :now"
                + " WHERE token = :token AND invalidated_at IS NULL")
        .setParameter("now", now)
        .setParameter("token", token)
        .executeUpdate();
  }
}
