package mx.saferoute.domain.rule;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.saferoute.domain.model.destination.DestinationSchedule;
import mx.saferoute.domain.model.session.SessionWindow;

/**
 * Convierte un horario en ventanas concretas en UTC (SDD §4.6, RF-028). Las horas locales se
 * resuelven con la base IANA del JDK; en el salto del horario de verano una hora inexistente se
 * desplaza hacia adelante y una hora repetida toma su primera ocurrencia.
 */
public final class ScheduleWindow {

  private ScheduleWindow() {}

  /** Ventana del horario en la fecha civil indicada, si el horario ocurre ese día. */
  public static Optional<SessionWindow> occurrence(
      DestinationSchedule schedule, ZoneId timeZone, LocalDate date) {
    if (!schedule.isActive() || !schedule.recurrence().occursOn(date)) {
      return Optional.empty();
    }
    Instant startsAt = atZone(date, schedule.windowStart(), timeZone);
    Instant endsAt = atZone(date, schedule.windowEnd(), timeZone);
    Instant arrivalDeadlineAt =
        schedule
            .expectedArrival()
            .map(expected ->
                atZone(date, expected, timeZone).plus(schedule.tolerance().asDuration()))
            .orElse(null);
    return Optional.of(new SessionWindow(date, startsAt, endsAt, arrivalDeadlineAt));
  }

  /** Ventanas cuyo inicio cae en [{@code from}, {@code to}), en orden cronológico. */
  public static List<SessionWindow> occurrencesStartingBetween(
      DestinationSchedule schedule, ZoneId timeZone, Instant from, Instant to) {
    List<SessionWindow> windows = new ArrayList<>();
    LocalDate first = from.atZone(timeZone).toLocalDate().minusDays(1);
    LocalDate last = to.atZone(timeZone).toLocalDate().plusDays(1);
    for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
      occurrence(schedule, timeZone, date)
          .filter(window -> !window.startsAt().isBefore(from) && window.startsAt().isBefore(to))
          .ifPresent(windows::add);
    }
    return windows;
  }

  private static Instant atZone(LocalDate date, LocalTime time, ZoneId timeZone) {
    return ZonedDateTime.of(date, time, timeZone).toInstant();
  }
}
