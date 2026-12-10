package mx.saferoute.app.feature.childmode.data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.data.DeviceEventEntity;

/** Conversión entre JSON, modelo y cola local del modo menor. Una geocerca sin destino se omite. */
public final class ChildModeMapper {

  private ChildModeMapper() {}

  public static GeofenceConfig geofences(ChildModeDtos.GeofencesDto dto) {
    List<GeofenceSpec> specs = new ArrayList<>();
    if (dto.geofences != null) {
      for (ChildModeDtos.GeofenceDto geofence : dto.geofences) {
        if (geofence.destinationId != null && geofence.radiusMeters > 0) {
          specs.add(
              new GeofenceSpec(
                  geofence.destinationId, geofence.latitude, geofence.longitude, geofence.radiusMeters));
        }
      }
    }
    return new GeofenceConfig(dto.configVersion, List.copyOf(specs));
  }

  public static ChildModeDtos.EventsRequest events(List<DeviceEventEntity> entities) {
    List<ChildModeDtos.EventDto> events = new ArrayList<>();
    for (DeviceEventEntity entity : entities) {
      ChildModeDtos.EventDto event = new ChildModeDtos.EventDto();
      event.eventId = entity.eventId;
      event.type = entity.type;
      event.destinationId = entity.destinationId;
      event.occurredAt = Instant.ofEpochMilli(entity.occurredAtMillis).toString();
      event.batteryLevel = entity.batteryLevel;
      if (entity.latitude != null && entity.longitude != null) {
        ChildModeDtos.EventLocationDto location = new ChildModeDtos.EventLocationDto();
        location.latitude = entity.latitude;
        location.longitude = entity.longitude;
        location.accuracyMeters = entity.accuracyMeters == null ? 0 : entity.accuracyMeters;
        location.isMock = entity.isMock;
        event.location = location;
      }
      events.add(event);
    }
    ChildModeDtos.EventsRequest request = new ChildModeDtos.EventsRequest();
    request.events = List.copyOf(events);
    return request;
  }

  /** Identificadores que el servidor ya procesó: aceptados, repetidos o rechazados para siempre. */
  public static List<String> processed(ChildModeDtos.EventsResponse response) {
    List<String> ids = new ArrayList<>();
    if (response.accepted != null) {
      ids.addAll(response.accepted);
    }
    if (response.duplicates != null) {
      ids.addAll(response.duplicates);
    }
    if (response.rejected != null) {
      for (ChildModeDtos.RejectedDto rejected : response.rejected) {
        if (rejected.eventId != null) {
          ids.add(rejected.eventId);
        }
      }
    }
    return ids;
  }
}
