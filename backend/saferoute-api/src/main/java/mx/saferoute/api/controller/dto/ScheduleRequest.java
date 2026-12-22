package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Horario de vigilancia (ETS §3.3, esquema Schedule). Con {@code once} se indica {@code
 * specificDate}; con {@code weekly}, {@code daysOfWeek}. Horas HH:mm locales de la zona del
 * destino.
 */
public record ScheduleRequest(
    @NotBlank(message = "Obligatorio")
        @Schema(allowableValues = {"once", "weekly"})
        @Pattern(regexp = "once|weekly", message = "Debe ser once o weekly")
        String recurrenceType,
    @Nullable LocalDate specificDate,
    @Nullable Set<DayOfWeek> daysOfWeek,
    @NotNull(message = "Obligatorio")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
        @Nullable String windowStartTime,
    @NotNull(message = "Obligatorio")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
        @Nullable String windowEndTime,
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
        @Nullable String expectedArrivalTime,
    @Min(value = 5, message = "Entre 5 y 60 minutos")
        @Max(value = 60, message = "Entre 5 y 60 minutos")
        @Nullable Integer toleranceMinutes) {}
