package mx.saferoute.application.dto;

import java.util.List;

/**
 * Configuración de geocercas para el dispositivo del menor (GET /device/geofences, RF-027): los
 * destinos vigilables asignados al menor y la versión que el dispositivo confirma en el latido.
 */
public record DeviceGeofences(int configVersion, List<DestinationView> geofences) {

  public DeviceGeofences {
    geofences = List.copyOf(geofences);
  }
}
