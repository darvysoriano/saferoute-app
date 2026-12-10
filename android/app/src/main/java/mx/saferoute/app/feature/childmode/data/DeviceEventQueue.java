package mx.saferoute.app.feature.childmode.data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.DeviceEventDao;
import mx.saferoute.app.core.data.DeviceEventEntity;
import org.jspecify.annotations.Nullable;

/**
 * Cola offline de eventos del dispositivo (RF-036): se guarda primero en Room y {@link
 * DeviceEventsWorker} la vacía cuando hay red. Métodos bloqueantes.
 */
@Singleton
public class DeviceEventQueue {

  /** Máximo por lote del contrato de POST /device/events. */
  public static final int BATCH_SIZE = 100;

  public static final String GEOFENCE_DWELL = "GEOFENCE_DWELL";
  public static final String GEOFENCE_EXIT = "GEOFENCE_EXIT";
  public static final String GEOFENCE_NOT_AVAILABLE = "GEOFENCE_NOT_AVAILABLE";

  private final DeviceEventDao dao;

  @Inject
  public DeviceEventQueue(DeviceEventDao dao) {
    this.dao = dao;
  }

  public void enqueue(
      String type,
      @Nullable String destinationId,
      Instant occurredAt,
      @Nullable LocationReading fix,
      @Nullable Integer batteryLevel) {
    DeviceEventEntity entity = new DeviceEventEntity();
    entity.eventId = UUID.randomUUID().toString();
    entity.type = type;
    entity.destinationId = destinationId;
    entity.occurredAtMillis = occurredAt.toEpochMilli();
    entity.batteryLevel = batteryLevel;
    if (fix != null) {
      entity.latitude = fix.latitude();
      entity.longitude = fix.longitude();
      entity.accuracyMeters = fix.accuracyMeters();
      entity.isMock = fix.isMock();
    }
    dao.insert(entity);
  }

  public List<DeviceEventEntity> nextBatch() {
    return dao.oldest(BATCH_SIZE);
  }

  public void remove(List<String> eventIds) {
    if (!eventIds.isEmpty()) {
      dao.delete(eventIds);
    }
  }

  public int size() {
    return dao.count();
  }

  public void clear() {
    dao.clear();
  }
}
