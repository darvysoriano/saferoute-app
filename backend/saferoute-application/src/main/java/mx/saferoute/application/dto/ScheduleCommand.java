package mx.saferoute.application.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Horario de un destino (RF-023, RF-024). Con {@code recurrenceType} {@code once} se indica {@code
 * specificDate}; con {@code weekly}, {@code daysOfWeek}. Las horas son locales de la zona horaria
 * del destino.
 *
 * @param toleranceMinutes nulo toma 15 minutos
 */
public record ScheduleCommand(
    String recurrenceType,
    @Nullable LocalDate specificDate,
    @Nullable Set<DayOfWeek> daysOfWeek,
    LocalTime windowStartTime,
    LocalTime windowEndTime,
    @Nullable LocalTime expectedArrivalTime,
    @Nullable Integer toleranceMinutes) {}
