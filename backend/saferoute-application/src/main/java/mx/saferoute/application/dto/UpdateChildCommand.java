package mx.saferoute.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * Edición parcial del perfil de un menor (RF-014). Un campo nulo conserva el valor actual; el año
 * de nacimiento se borra con {@code isBirthYearCleared}, que no se combina con un año nuevo.
 */
public record UpdateChildCommand(
    @Nullable String displayName, @Nullable Integer birthYear, boolean isBirthYearCleared) {}
