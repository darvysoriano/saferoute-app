package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Pausa o reanuda un destino (RF-025). */
public record DestinationStatusRequest(
    @NotBlank(message = "Obligatorio")
        @Schema(allowableValues = {"active", "paused"})
        @Pattern(regexp = "active|paused", message = "Debe ser active o paused")
        String status) {}
