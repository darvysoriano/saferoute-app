package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Evento del lote de POST /device/events (SDD §7.8). GEOFENCE_DWELL y GEOFENCE_EXIT requieren
 * destino y ubicación.
 *
 * @param type GEOFENCE_DWELL, GEOFENCE_EXIT, PERMISSION_CHANGED, BATTERY_LOW o
 *     GEOFENCE_NOT_AVAILABLE
 */
public record DeviceEventCommand(
    UUID eventId,
    @Nullable String type,
    @Nullable UUID destinationId,
    @Nullable Instant occurredAt,
    @Nullable Double latitude,
    @Nullable Double longitude,
    @Nullable Double accuracyMeters,
    boolean isMock) {}
