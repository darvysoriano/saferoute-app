package mx.saferoute.api.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record CreateChildRequest(
    @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 50, message = "El nombre admite hasta 50 caracteres")
        String displayName,
    @Min(value = 2000, message = "Año de nacimiento fuera de rango")
        @Max(value = 2100, message = "Año de nacimiento fuera de rango")
        @Nullable Integer birthYear) {}
