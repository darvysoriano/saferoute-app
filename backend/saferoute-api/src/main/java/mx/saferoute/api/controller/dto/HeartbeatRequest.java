package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/** Latido del dispositivo (SDD §7.8): permisos, batería y versión de configuración aplicada. */
public record HeartbeatRequest(
    @NotBlank(message = "Obligatorio")
        @Schema(allowableValues = {"always", "while_in_use", "denied"})
        @Pattern(
            regexp = "always|while_in_use|denied",
            message = "Debe ser always, while_in_use o denied")
        String locationPermission,
    @NotNull(message = "Obligatorio") @Nullable Boolean isPreciseLocation,
    @NotNull(message = "Obligatorio") @Nullable Boolean isBatteryOptimizationExempt,
    @Min(value = 0, message = "Entre 0 y 100") @Max(value = 100, message = "Entre 0 y 100")
        @Nullable Integer batteryLevel,
    @NotNull(message = "Obligatorio") @Min(value = 0, message = "No negativa")
        @Nullable Integer appliedConfigVersion) {}
