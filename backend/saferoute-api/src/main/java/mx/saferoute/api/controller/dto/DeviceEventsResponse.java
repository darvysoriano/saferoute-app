package mx.saferoute.api.controller.dto;

import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.DeviceEventBatchResult;

/**
 * Resultado del lote (SDD §7.8): el dispositivo retira de su cola los aceptados y los duplicados, y
 * descarta los rechazados sin reintentar.
 */
public record DeviceEventsResponse(
    List<UUID> accepted, List<UUID> duplicates, List<Rejected> rejected) {

  public record Rejected(UUID eventId, String code) {}

  public static DeviceEventsResponse from(DeviceEventBatchResult result) {
    return new DeviceEventsResponse(
        result.accepted(),
        result.duplicates(),
        result.rejected().stream()
            .map(rejected -> new Rejected(rejected.eventId(), rejected.code()))
            .toList());
  }
}
