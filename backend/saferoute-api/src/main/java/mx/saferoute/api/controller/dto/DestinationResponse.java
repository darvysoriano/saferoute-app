package mx.saferoute.api.controller.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.DestinationView;
import org.jspecify.annotations.Nullable;

/**
 * Destino con su estado de sincronización por menor (ETS §3.3, esquema Destination). {@code
 * syncStatus.status} es {@code pending} hasta que el dispositivo del menor confirma la versión que
 * incluye el último cambio (RF-027).
 */
public record DestinationResponse(
    UUID destinationId,
    UUID familyGroupId,
    String name,
    String icon,
    @Nullable String address,
    double latitude,
    double longitude,
    int radiusMeters,
    String timeZoneId,
    List<UUID> childIds,
    List<ScheduleResponse> schedules,
    String status,
    int configVersion,
    List<SyncStatus> syncStatus,
    Instant createdAt) {

  public record SyncStatus(UUID childId, String status) {}

  public static DestinationResponse from(DestinationView view) {
    return new DestinationResponse(
        view.destinationId().value(),
        view.familyGroupId().value(),
        view.name(),
        view.icon(),
        view.address(),
        view.latitude(),
        view.longitude(),
        view.radiusMeters(),
        view.timeZoneId(),
        view.childIds().stream().map(childId -> childId.value()).toList(),
        view.schedules().stream().map(ScheduleResponse::from).toList(),
        view.status(),
        view.configVersion(),
        view.syncStatus().stream()
            .map(sync ->
                new SyncStatus(sync.childId().value(), sync.isSynced() ? "synced" : "pending"))
            .toList(),
        view.createdAt());
  }
}
