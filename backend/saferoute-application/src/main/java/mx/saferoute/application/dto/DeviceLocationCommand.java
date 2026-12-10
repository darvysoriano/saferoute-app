package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Lectura de POST /device/locations (SDD §7.8, §9.4): respuesta a una solicitud o lectura
 * espontánea del dispositivo.
 */
public record DeviceLocationCommand(
    @Nullable UUID locationRequestId,
    @Nullable Double latitude,
    @Nullable Double longitude,
    @Nullable Double accuracyMeters,
    @Nullable Instant capturedAt,
    boolean isMock) {}
