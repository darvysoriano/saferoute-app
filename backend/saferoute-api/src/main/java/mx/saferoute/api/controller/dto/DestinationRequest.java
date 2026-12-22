package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Alta o reemplazo de un destino (ETS §3.3, esquema DestinationRequest). */
public record DestinationRequest(
    @NotBlank(message = "Obligatorio") @Size(max = 50, message = "Hasta 50 caracteres") String name,
    @NotBlank(message = "Obligatorio")
        @Schema(allowableValues = {"school", "home", "sports", "music", "family", "other"})
        @Pattern(
            regexp = "school|home|sports|music|family|other",
            message = "Debe ser school, home, sports, music, family u other")
        String icon,
    @Size(max = 500, message = "Hasta 500 caracteres") @Nullable String address,
    @NotNull(message = "Obligatorio")
        @DecimalMin(value = "-90", message = "Entre -90 y 90")
        @DecimalMax(value = "90", message = "Entre -90 y 90")
        @Nullable Double latitude,
    @NotNull(message = "Obligatorio")
        @DecimalMin(value = "-180", message = "Entre -180 y 180")
        @DecimalMax(value = "180", message = "Entre -180 y 180")
        @Nullable Double longitude,
    @Min(value = 100, message = "Entre 100 y 1000 metros")
        @Max(value = 1000, message = "Entre 100 y 1000 metros")
        @Nullable Integer radiusMeters,
    @NotBlank(message = "Obligatorio") @Size(max = 50, message = "Hasta 50 caracteres")
        String timeZoneId,
    @NotEmpty(message = "Al menos un menor") @Nullable List<UUID> childIds,
    @NotEmpty(message = "Al menos un horario") @Valid @Nullable List<ScheduleRequest> schedules) {}
