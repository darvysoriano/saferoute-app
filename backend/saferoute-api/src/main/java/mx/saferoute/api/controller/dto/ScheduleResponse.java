package mx.saferoute.api.controller.dto;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.ScheduleView;
import org.jspecify.annotations.Nullable;

/**
 * Horario vigente. {@code nextWindowStartsAt} y {@code nextWindowEndsAt} son la próxima ventana en
 * UTC calculada con la zona del destino (RF-028); nulos si el destino está pausado o no hay
 * ocurrencia en los próximos 8 días.
 */
public record ScheduleResponse(
    UUID scheduleId,
    String recurrenceType,
    @Nullable LocalDate specificDate,
    @Nullable List<DayOfWeek> daysOfWeek,
    String windowStartTime,
    String windowEndTime,
    @Nullable String expectedArrivalTime,
    int toleranceMinutes,
    @Nullable Instant nextWindowStartsAt,
    @Nullable Instant nextWindowEndsAt) {

  private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

  public static ScheduleResponse from(ScheduleView view) {
    LocalTime expected = view.expectedArrivalTime();
    return new ScheduleResponse(
        view.scheduleId().value(),
        view.recurrenceType(),
        view.specificDate(),
        view.daysOfWeek() == null ? null : view.daysOfWeek().stream().sorted().toList(),
        view.windowStartTime().format(HH_MM),
        view.windowEndTime().format(HH_MM),
        expected == null ? null : expected.format(HH_MM),
        view.toleranceMinutes(),
        view.nextWindowStartsAt(),
        view.nextWindowEndsAt());
  }
}
