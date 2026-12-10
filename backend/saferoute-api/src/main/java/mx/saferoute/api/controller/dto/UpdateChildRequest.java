package mx.saferoute.api.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Edición parcial: un campo ausente o nulo conserva su valor. El año de nacimiento se borra con
 * {@code clearBirthYear: true}, que no se combina con {@code birthYear}.
 */
public record UpdateChildRequest(
    @Size(min = 1, max = 50, message = "El nombre admite de 1 a 50 caracteres")
        @Nullable String displayName,
    @Min(value = 2000, message = "Año de nacimiento fuera de rango")
        @Max(value = 2100, message = "Año de nacimiento fuera de rango")
        @Nullable Integer birthYear,
    @Nullable Boolean clearBirthYear) {}
