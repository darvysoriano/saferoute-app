package mx.saferoute.api.controller.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Lectura del dispositivo (POST /device/locations, SDD §7.8, §9.4). {@code locationRequestId} es el
 * del mensaje LOCATION_REQUEST que la originó, o nulo si es espontánea.
 */
public record DeviceLocationRequest(
    @Nullable UUID locationRequestId,
    @NotNull(message = "Obligatorio")
        @DecimalMin(value = "-90", message = "Entre -90 y 90")
        @DecimalMax(value = "90", message = "Entre -90 y 90")
        @Nullable Double latitude,
    @NotNull(message = "Obligatorio")
        @DecimalMin(value = "-180", message = "Entre -180 y 180")
        @DecimalMax(value = "180", message = "Entre -180 y 180")
        @Nullable Double longitude,
    @NotNull(message = "Obligatorio") @PositiveOrZero(message = "No negativa")
        @Nullable Double accuracyMeters,
    @NotNull(message = "Obligatorio") @Nullable Instant capturedAt,
    @Nullable Boolean isMock) {}
