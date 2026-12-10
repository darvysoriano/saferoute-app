package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.util.UUID;
import mx.saferoute.application.port.LocationSampleStore;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.device.DeviceId;
import org.jspecify.annotations.Nullable;

/** Ubicaciones puntuales sobre la tabla particionada location_sample (RF-044, RF-046). */
public final class JpaLocationSampleStore implements LocationSampleStore {

  private final EntityManager entityManager;

  public JpaLocationSampleStore(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public void save(
      DeviceId deviceId,
      ChildId childId,
      @Nullable UUID locationRequestId,
      String source,
      LocationFix fix) {
    entityManager
        .createNativeQuery(
            "INSERT INTO location_sample (device_id, child_id, location_request_id, source,"
                + " captured_at, latitude, longitude, accuracy_meters, is_mock)"
                + " VALUES (:deviceId, :childId, CAST(:requestId AS uuid), :source, :capturedAt,"
                + " :latitude, :longitude, :accuracy, :isMock)")
        .setParameter("deviceId", deviceId.value())
        .setParameter("childId", childId.value())
        .setParameter("requestId", locationRequestId == null ? null : locationRequestId.toString())
        .setParameter("source", source)
        .setParameter("capturedAt", Timestamp.from(fix.capturedAt()))
        .setParameter(
            "latitude",
            BigDecimal.valueOf(fix.point().latitude()).setScale(6, RoundingMode.HALF_UP))
        .setParameter(
            "longitude",
            BigDecimal.valueOf(fix.point().longitude()).setScale(6, RoundingMode.HALF_UP))
        .setParameter(
            "accuracy", BigDecimal.valueOf(fix.accuracyMeters()).setScale(1, RoundingMode.HALF_UP))
        .setParameter("isMock", fix.isMock())
        .executeUpdate();
  }
}
