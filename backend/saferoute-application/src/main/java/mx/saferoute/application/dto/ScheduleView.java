package mx.saferoute.application.dto;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import mx.saferoute.domain.model.destination.DestinationScheduleId;
import org.jspecify.annotations.Nullable;

/**
 * Horario vigente de un destino. {@code nextWindowStartsAt} y {@code nextWindowEndsAt} son la
 * próxima ventana en UTC según la zona del destino (RF-028); nulos si el destino no se vigila o no
 * hay ocurrencia en los próximos 8 días.
 */
public record ScheduleView(
    DestinationScheduleId scheduleId,
    String recurrenceType,
    @Nullable LocalDate specificDate,
    @Nullable Set<DayOfWeek> daysOfWeek,
    LocalTime windowStartTime,
    LocalTime windowEndTime,
    @Nullable LocalTime expectedArrivalTime,
    int toleranceMinutes,
    @Nullable Instant nextWindowStartsAt,
    @Nullable Instant nextWindowEndsAt) {}
