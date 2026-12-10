package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.port.NotificationPreferenceRepository;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.NotificationPreference;

/** Preferencias de aviso sobre la tabla notification_preference (RF-053). */
public final class JpaNotificationPreferenceRepository implements NotificationPreferenceRepository {

  private final EntityManager entityManager;

  public JpaNotificationPreferenceRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public List<NotificationPreference> findFor(
      Collection<GuardianId> guardianIds, SafetyEventType type) {
    if (guardianIds.isEmpty()) {
      return List.of();
    }
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT p.guardian_id, p.destination_id, p.is_enabled, p.is_priority"
                    + " FROM notification_preference p JOIN cat_event_type t"
                    + " ON t.event_type_id = p.event_type_id"
                    + " WHERE p.guardian_id IN (:guardianIds) AND t.code = :type AND p.is_active")
            .setParameter("guardianIds", guardianIds.stream().map(GuardianId::value).toList())
            .setParameter("type", type.name())
            .getResultList();
    return rows.stream()
        .map(row -> (Object[]) row)
        .map(columns ->
            new NotificationPreference(
                new GuardianId((UUID) columns[0]),
                columns[1] == null ? null : new DestinationId((UUID) columns[1]),
                type,
                (Boolean) columns[2],
                (Boolean) columns[3]))
        .toList();
  }

  @Override
  public List<NotificationPreference> findByGuardian(GuardianId guardianId) {
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT p.destination_id, t.code, p.is_enabled, p.is_priority"
                    + " FROM notification_preference p JOIN cat_event_type t"
                    + " ON t.event_type_id = p.event_type_id"
                    + " WHERE p.guardian_id = :guardianId AND p.is_active")
            .setParameter("guardianId", guardianId.value())
            .getResultList();
    return rows.stream()
        .map(row -> (Object[]) row)
        .map(columns ->
            new NotificationPreference(
                guardianId,
                columns[0] == null ? null : new DestinationId((UUID) columns[0]),
                SafetyEventType.valueOf((String) columns[1]),
                (Boolean) columns[2],
                (Boolean) columns[3]))
        .toList();
  }

  /** Inserta o actualiza por la restricción única (NULLS NOT DISTINCT: una global por tipo). */
  @Override
  public void saveAll(List<NotificationPreference> preferences) {
    for (NotificationPreference preference : preferences) {
      entityManager
          .createNativeQuery(
              "INSERT INTO notification_preference"
                  + " (guardian_id, destination_id, event_type_id, is_enabled, is_priority)"
                  + " SELECT :guardianId, CAST(:destinationId AS uuid), t.event_type_id,"
                  + " :isEnabled, :isPriority FROM cat_event_type t WHERE t.code = :type"
                  + " ON CONFLICT ON CONSTRAINT"
                  + " uq_notification_preference_guardian_destination_event_type"
                  + " DO UPDATE SET is_enabled = EXCLUDED.is_enabled,"
                  + " is_priority = EXCLUDED.is_priority, is_active = true, updated_at = now()")
          .setParameter("guardianId", preference.guardianId().value())
          .setParameter(
              "destinationId",
              preference.destination().map(id -> id.value().toString()).orElse(null))
          .setParameter("isEnabled", preference.isEnabled())
          .setParameter("isPriority", preference.isPriority())
          .setParameter("type", preference.eventType().name())
          .executeUpdate();
    }
  }
}
