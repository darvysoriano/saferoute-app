package mx.saferoute.api.controller.dto;

import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.DeviceGeofences;
import org.jspecify.annotations.Nullable;

/**
 * Geocercas del menor para su dispositivo (GET /device/geofences, RF-027). El dispositivo registra
 * cada destino como geocerca circular y confirma {@code configVersion} en el latido.
 */
public record DeviceGeofencesResponse(int configVersion, List<Geofence> geofences) {

  public record Geofence(
      UUID destinationId,
      String name,
      String icon,
      @Nullable String address,
      double latitude,
      double longitude,
      int radiusMeters,
      String timeZoneId,
      List<ScheduleResponse> schedules) {}

  public static DeviceGeofencesResponse from(DeviceGeofences geofences) {
    return new DeviceGeofencesResponse(
        geofences.configVersion(),
        geofences.geofences().stream()
            .map(view ->
                new Geofence(
                    view.destinationId().value(),
                    view.name(),
                    view.icon(),
                    view.address(),
                    view.latitude(),
                    view.longitude(),
                    view.radiusMeters(),
                    view.timeZoneId(),
                    view.schedules().stream().map(ScheduleResponse::from).toList()))
            .toList());
  }
}
