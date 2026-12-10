package mx.saferoute.api.controller.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Lote de eventos del dispositivo (SDD §7.8), máximo 100. Solo la estructura se valida aquí: un
 * evento con datos inválidos vuelve en {@code rejected} con su código, sin rechazar el lote.
 */
public record DeviceEventsRequest(
    @NotNull(message = "Obligatorio")
        @Size(max = 100, message = "Hasta 100 eventos por lote")
        @Valid
        @Nullable List<Event> events) {

  /**
   * @param type GEOFENCE_DWELL, GEOFENCE_EXIT, PERMISSION_CHANGED, BATTERY_LOW o
   *     GEOFENCE_NOT_AVAILABLE
   * @param occurredAt hora del dispositivo; se conserva para deduplicar los reintentos
   */
  public record Event(
      @NotNull(message = "Obligatorio") @Nullable UUID eventId,
      @Nullable String type,
      @Nullable UUID destinationId,
      @Nullable Instant occurredAt,
      @Nullable Location location,
      @Nullable Integer batteryLevel) {}

  public record Location(
      @Nullable Double latitude,
      @Nullable Double longitude,
      @Nullable Double accuracyMeters,
      @Nullable Boolean isMock) {}
}
