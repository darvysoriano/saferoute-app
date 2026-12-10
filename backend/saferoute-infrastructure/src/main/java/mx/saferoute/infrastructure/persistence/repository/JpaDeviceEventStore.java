package mx.saferoute.infrastructure.persistence.repository;

import static mx.saferoute.infrastructure.persistence.repository.JpaSafetyEventRepository.scaled;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.DeviceEventOutcome;
import mx.saferoute.application.port.DeviceEventRecord;
import mx.saferoute.application.port.DeviceEventStore;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import org.jspecify.annotations.Nullable;

/**
 * Eventos del dispositivo sobre la tabla particionada device_event, con SQL directo. Un reintento
 * se reconoce por su eventId (RF-037): la clave primaria incluye la columna de partición, así que
 * además de {@code ON CONFLICT DO NOTHING} se comprueba que el identificador no exista en ninguna
 * partición, sin excepciones que reviertan la transacción.
 */
public final class JpaDeviceEventStore implements DeviceEventStore {

  private final EntityManager entityManager;

  public JpaDeviceEventStore(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public boolean insertIfAbsent(DeviceEventRecord event) {
    @Nullable LocationFix location = event.location();
    return entityManager
            .createNativeQuery(
                "INSERT INTO device_event (device_event_id, device_id, type, destination_id,"
                    + " occurred_at, effective_occurred_at, received_at, latitude, longitude,"
                    + " accuracy_meters, is_mock, processing_status) SELECT CAST(:id AS uuid),"
                    + " CAST(:deviceId AS uuid), CAST(:type AS varchar), CAST(:destinationId AS uuid),"
                    + " CAST(:occurredAt AS timestamptz), CAST(:effective AS timestamptz),"
                    + " CAST(:receivedAt AS timestamptz), CAST(:latitude AS numeric),"
                    + " CAST(:longitude AS numeric), CAST(:accuracy AS numeric),"
                    + " CAST(:isMock AS boolean), 'pending'"
                    // RF-037 deduplica por eventId; la clave primaria incluye occurred_at por la
                    // partición, así que un reenvío con otra hora se detecta aquí.
                    + " WHERE NOT EXISTS (SELECT 1 FROM device_event WHERE device_event_id = CAST(:id AS uuid))"
                    + " ON CONFLICT (device_event_id, occurred_at) DO NOTHING")
            .setParameter("id", event.eventId())
            .setParameter("deviceId", event.deviceId().value())
            .setParameter("type", event.type())
            .setParameter(
                "destinationId",
                event.destinationId() == null ? null : event.destinationId().value())
            .setParameter("occurredAt", event.occurredAt())
            .setParameter("effective", event.effectiveOccurredAt())
            .setParameter("receivedAt", event.receivedAt())
            .setParameter(
                "latitude", location == null ? null : scaled(location.point().latitude(), 6))
            .setParameter(
                "longitude", location == null ? null : scaled(location.point().longitude(), 6))
            .setParameter(
                "accuracy", location == null ? null : scaled(location.accuracyMeters(), 1))
            .setParameter("isMock", location != null && location.isMock())
            .executeUpdate()
        == 1;
  }

  @Override
  public void markProcessed(UUID eventId, Instant occurredAt, DeviceEventOutcome outcome) {
    entityManager
        .createNativeQuery(
            "UPDATE device_event SET processing_status = :status"
                + " WHERE device_event_id = :id AND occurred_at = :occurredAt")
        .setParameter("status", outcome.name().toLowerCase(Locale.ROOT))
        .setParameter("id", eventId)
        .setParameter("occurredAt", occurredAt)
        .executeUpdate();
  }

  @Override
  public Optional<LocationFix> latestLocation(ChildId childId) {
    List<?> rows =
        entityManager
            .createNativeQuery(
                // Eventos del dispositivo y lecturas de verificación o bajo demanda
                // (location_sample).
                "SELECT latitude, longitude, accuracy_meters, at, is_mock FROM ("
                    + " (SELECT e.latitude, e.longitude, e.accuracy_meters, e.effective_occurred_at AS at,"
                    + " e.is_mock FROM device_event e JOIN device d ON d.device_id = e.device_id"
                    + " WHERE d.child_id = :childId AND e.latitude IS NOT NULL"
                    + " ORDER BY e.effective_occurred_at DESC LIMIT 1)"
                    + " UNION ALL"
                    + " (SELECT s.latitude, s.longitude, s.accuracy_meters, s.captured_at AS at, s.is_mock"
                    + " FROM location_sample s WHERE s.child_id = :childId AND s.is_active"
                    + " ORDER BY s.captured_at DESC LIMIT 1)"
                    + ") latest ORDER BY at DESC LIMIT 1")
            .setParameter("childId", childId.value())
            .getResultList();
    if (rows.isEmpty()) {
      return Optional.empty();
    }
    Object[] row = (Object[]) rows.getFirst();
    return Optional.of(
        new LocationFix(
            new GeoPoint(((BigDecimal) row[0]).doubleValue(), ((BigDecimal) row[1]).doubleValue()),
            ((BigDecimal) row[2]).doubleValue(),
            instant(row[3]),
            (Boolean) row[4]));
  }

  private static Instant instant(Object value) {
    return switch (value) {
      case Instant instant -> instant;
      case OffsetDateTime offset -> offset.toInstant();
      case Timestamp timestamp -> timestamp.toInstant();
      default -> throw new IllegalStateException("Tipo de fecha inesperado: " + value.getClass());
    };
  }
}
