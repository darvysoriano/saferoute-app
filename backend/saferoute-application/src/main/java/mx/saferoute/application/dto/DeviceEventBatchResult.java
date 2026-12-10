package mx.saferoute.application.dto;

import java.util.List;
import java.util.UUID;

/**
 * Resultado de un lote de eventos (SDD §7.8). Los aceptados y los duplicados se retiran de la cola
 * del dispositivo; los rechazados se descartan sin reintentar.
 */
public record DeviceEventBatchResult(
    List<UUID> accepted, List<UUID> duplicates, List<Rejected> rejected) {

  public DeviceEventBatchResult {
    accepted = List.copyOf(accepted);
    duplicates = List.copyOf(duplicates);
    rejected = List.copyOf(rejected);
  }

  public record Rejected(UUID eventId, String code) {}
}
