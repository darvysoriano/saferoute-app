package mx.saferoute.app.feature.destinations.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Destino con su horario semanal (RF-020 a RF-028). {@code isPendingSync}: algún menor aún no
 * confirma la última versión (RF-027).
 */
public record Destination(
    String destinationId,
    String name,
    String icon,
    @Nullable String address,
    double latitude,
    double longitude,
    int radiusMeters,
    String timeZoneId,
    List<String> childIds,
    DestinationForm.@Nullable Schedule schedule,
    String status,
    boolean isPendingSync) {

  public boolean isPaused() {
    return "paused".equals(status);
  }
}
