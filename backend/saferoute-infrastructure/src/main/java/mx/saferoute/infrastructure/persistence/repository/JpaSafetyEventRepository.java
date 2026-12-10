package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.SafetyEventRepository;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.DedupKey;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.jspecify.annotations.Nullable;

/**
 * Eventos de seguridad sobre la tabla safety_event. La inserción usa {@code ON CONFLICT (dedup_key)
 * DO NOTHING}: un hecho ya registrado no falla ni revierte la transacción, simplemente no se
 * duplica. El tipo se resuelve contra el catálogo cat_event_type por su código.
 */
public final class JpaSafetyEventRepository implements SafetyEventRepository {

  private final EntityManager entityManager;

  public JpaSafetyEventRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public boolean insertIfAbsent(SafetyEvent event) {
    @Nullable LocationFix location = event.location().orElse(null);
    return entityManager
            .createNativeQuery(
                "INSERT INTO safety_event (safety_event_id, child_id, event_type_id,"
                    + " watch_session_id, destination_id, occurred_at, latitude, longitude,"
                    + " accuracy_meters, is_location_unverified, detected_by, actor_guardian_id,"
                    + " dedup_key) SELECT CAST(:id AS uuid), CAST(:childId AS uuid), t.event_type_id,"
                    + " CAST(:sessionId AS uuid), CAST(:destinationId AS uuid),"
                    + " CAST(:occurredAt AS timestamptz), CAST(:latitude AS numeric),"
                    + " CAST(:longitude AS numeric), CAST(:accuracy AS numeric),"
                    + " CAST(:isUnverified AS boolean), CAST(:detectedBy AS varchar),"
                    + " CAST(:actorId AS uuid), CAST(:dedupKey AS varchar) FROM cat_event_type t"
                    + " WHERE t.code = :type ON CONFLICT (dedup_key) DO NOTHING")
            .setParameter("id", event.id().value())
            .setParameter("childId", event.childId().value())
            .setParameter("sessionId", event.watchSessionId().map(id -> id.value()).orElse(null))
            .setParameter("destinationId", event.destinationId().map(id -> id.value()).orElse(null))
            .setParameter("occurredAt", event.occurredAt())
            .setParameter(
                "latitude", location == null ? null : scaled(location.point().latitude(), 6))
            .setParameter(
                "longitude", location == null ? null : scaled(location.point().longitude(), 6))
            .setParameter(
                "accuracy", location == null ? null : scaled(location.accuracyMeters(), 1))
            .setParameter("isUnverified", event.isLocationUnverified())
            .setParameter(
                "detectedBy",
                event.detectedBy().map(by -> by.name().toLowerCase(Locale.ROOT)).orElse(null))
            .setParameter("actorId", event.actorGuardianId().map(GuardianId::value).orElse(null))
            .setParameter("dedupKey", event.dedupKey().value())
            .setParameter("type", event.type().name())
            .executeUpdate()
        == 1;
  }

  @Override
  public Optional<SafetyEvent> findById(SafetyEventId safetyEventId) {
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT t.code, e.child_id, e.watch_session_id, e.destination_id, e.occurred_at,"
                    + " e.latitude, e.longitude, e.accuracy_meters, e.is_location_unverified,"
                    + " e.detected_by, e.actor_guardian_id, e.dedup_key FROM safety_event e"
                    + " JOIN cat_event_type t ON t.event_type_id = e.event_type_id"
                    + " WHERE e.safety_event_id = :id")
            .setParameter("id", safetyEventId.value())
            .getResultList();
    if (rows.isEmpty()) {
      return Optional.empty();
    }
    Object[] c = (Object[]) rows.getFirst();
    Instant occurredAt = JpaNotificationRepository.instant(c[4]);
    LocationFix location =
        c[5] == null
            ? null
            : new LocationFix(
                new GeoPoint(((BigDecimal) c[5]).doubleValue(), ((BigDecimal) c[6]).doubleValue()),
                ((BigDecimal) c[7]).doubleValue(),
                occurredAt,
                (Boolean) c[8]);
    return Optional.of(
        SafetyEvent.rehydrate(
            safetyEventId,
            SafetyEventType.valueOf((String) c[0]),
            new ChildId((UUID) c[1]),
            c[2] == null ? null : new WatchSessionId((UUID) c[2]),
            c[3] == null ? null : new DestinationId((UUID) c[3]),
            occurredAt,
            location,
            c[9] == null ? null : DetectedBy.valueOf(((String) c[9]).toUpperCase(Locale.ROOT)),
            c[10] == null ? null : new GuardianId((UUID) c[10]),
            new DedupKey((String) c[11])));
  }

  static BigDecimal scaled(double value, int scale) {
    return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
  }
}
