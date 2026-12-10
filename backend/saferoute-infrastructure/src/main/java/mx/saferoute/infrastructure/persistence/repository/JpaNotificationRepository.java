package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.dto.InboxItem;
import mx.saferoute.application.port.NotificationRepository;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationId;
import mx.saferoute.domain.model.notification.NotificationPriority;
import mx.saferoute.domain.model.notification.NotificationStatus;
import mx.saferoute.infrastructure.persistence.entity.NotificationEntity;
import org.jspecify.annotations.Nullable;

/**
 * Agregado Notification sobre la tabla notification, y lectura de la bandeja uniendo safety_event y
 * cat_event_type. La inserción usa {@code ON CONFLICT DO NOTHING} sobre la unicidad por evento y
 * tutor: un mismo evento no se notifica dos veces al mismo tutor.
 */
public final class JpaNotificationRepository implements NotificationRepository {

  private final EntityManager entityManager;

  public JpaNotificationRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public boolean insertIfAbsent(Notification notification) {
    return entityManager
            .createNativeQuery(
                "INSERT INTO notification (notification_id, safety_event_id, guardian_id, priority,"
                    + " status) VALUES (:id, :eventId, :guardianId, :priority, :status)"
                    + " ON CONFLICT ON CONSTRAINT uq_notification_safety_event_id_guardian_id"
                    + " DO NOTHING")
            .setParameter("id", notification.id().value())
            .setParameter("eventId", notification.safetyEventId().value())
            .setParameter("guardianId", notification.guardianId().value())
            .setParameter("priority", lower(notification.priority()))
            .setParameter("status", lower(notification.status()))
            .executeUpdate()
        == 1;
  }

  @Override
  public Optional<Notification> findById(NotificationId notificationId) {
    return Optional.ofNullable(entityManager.find(NotificationEntity.class, notificationId.value()))
        .map(JpaNotificationRepository::toDomain);
  }

  @Override
  public void save(Notification notification) {
    NotificationEntity entity =
        entityManager.find(NotificationEntity.class, notification.id().value());
    if (entity == null) {
      throw new IllegalStateException("La notificación no existe; se inserta con insertIfAbsent");
    }
    entity.setStatus(lower(notification.status()));
    entity.setAttempts((short) notification.attempts());
    entity.setProviderMessageId(notification.providerMessageId().orElse(null));
    entity.setLastErrorCode(notification.lastErrorCode().orElse(null));
    entity.setSentAt(notification.sentAt().orElse(null));
    entity.setReadAt(notification.readAt().orElse(null));
  }

  @Override
  public List<InboxItem> findInbox(
      GuardianId guardianId, @Nullable NotificationId before, int limit) {
    // notification_id es UUID v7: ordenar por él es ordenar por fecha de creación.
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT n.notification_id, e.safety_event_id, t.code, e.child_id, e.destination_id,"
                    + " e.occurred_at, n.priority, n.status, e.is_location_unverified, n.read_at"
                    + " FROM notification n JOIN safety_event e ON e.safety_event_id = n.safety_event_id"
                    + " JOIN cat_event_type t ON t.event_type_id = e.event_type_id"
                    + " WHERE n.guardian_id = :guardianId"
                    + " AND (CAST(:before AS uuid) IS NULL OR n.notification_id < CAST(:before AS uuid))"
                    + " ORDER BY n.notification_id DESC LIMIT :limit")
            .setParameter("guardianId", guardianId.value())
            .setParameter("before", before == null ? null : before.value())
            .setParameter("limit", limit)
            .getResultList();
    return rows.stream()
        .map(row -> (Object[]) row)
        .map(columns ->
            new InboxItem(
                new NotificationId((UUID) columns[0]),
                new SafetyEventId((UUID) columns[1]),
                SafetyEventType.valueOf((String) columns[2]),
                new ChildId((UUID) columns[3]),
                columns[4] == null ? null : new DestinationId((UUID) columns[4]),
                instant(columns[5]),
                NotificationPriority.valueOf(((String) columns[6]).toUpperCase(Locale.ROOT)),
                NotificationStatus.valueOf(((String) columns[7]).toUpperCase(Locale.ROOT)),
                (Boolean) columns[8],
                columns[9] == null ? null : instant(columns[9])))
        .toList();
  }

  static Instant instant(Object value) {
    return switch (value) {
      case Instant instant -> instant;
      case OffsetDateTime offset -> offset.toInstant();
      case Timestamp timestamp -> timestamp.toInstant();
      default -> throw new IllegalStateException("Tipo de fecha inesperado: " + value.getClass());
    };
  }

  private static String lower(Enum<?> value) {
    return value.name().toLowerCase(Locale.ROOT);
  }

  private static Notification toDomain(NotificationEntity entity) {
    return Notification.rehydrate(
        new NotificationId(entity.getNotificationId()),
        new SafetyEventId(entity.getSafetyEventId()),
        new GuardianId(entity.getGuardianId()),
        NotificationPriority.valueOf(entity.getPriority().toUpperCase(Locale.ROOT)),
        NotificationStatus.valueOf(entity.getStatus().toUpperCase(Locale.ROOT)),
        entity.getAttempts(),
        entity.getProviderMessageId(),
        entity.getLastErrorCode(),
        entity.getSentAt(),
        entity.getReadAt());
  }
}
