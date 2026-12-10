package mx.saferoute.api.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Pausa o reanuda un destino (RF-025). */
public record DestinationStatusRequest(
    @NotBlank(message = "Obligatorio")
        @Pattern(regexp = "active|paused", message = "Debe ser active o paused")
        String status) {}
