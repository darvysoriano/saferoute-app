package mx.saferoute.domain.model.destination;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** Recurrencia de un horario: una fecha única o días de la semana (RF-024). */
public sealed interface Recurrence permits Recurrence.Once, Recurrence.Weekly {

  boolean occursOn(LocalDate date);

  /** Una sola fecha civil, en la zona horaria del destino. */
  record Once(LocalDate date) implements Recurrence {
    public Once {
      Objects.requireNonNull(date, "date");
    }

    @Override
    public boolean occursOn(LocalDate candidate) {
      return date.equals(candidate);
    }
  }

  /** Días de la semana; al menos uno. */
  record Weekly(Set<DayOfWeek> days) implements Recurrence {
    public Weekly {
      Objects.requireNonNull(days, "days");
      if (days.isEmpty()) {
        throw new IllegalArgumentException("Una recurrencia semanal requiere al menos un día");
      }
      days = Set.copyOf(EnumSet.copyOf(days));
    }

    @Override
    public boolean occursOn(LocalDate candidate) {
      return days.contains(candidate.getDayOfWeek());
    }
  }
}
