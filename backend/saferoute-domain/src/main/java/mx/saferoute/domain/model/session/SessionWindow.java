package mx.saferoute.domain.model.session;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Ventana concreta de una sesión, ya convertida a instantes UTC.
 *
 * @param sessionDate fecha civil en la zona horaria del destino
 * @param startsAt apertura de la ventana
 * @param endsAt cierre de la ventana
 * @param arrivalDeadlineAt hora esperada más tolerancia; nulo si el horario no tiene hora esperada
 */
public record SessionWindow(
    LocalDate sessionDate, Instant startsAt, Instant endsAt, @Nullable Instant arrivalDeadlineAt) {

  public SessionWindow {
    Objects.requireNonNull(sessionDate, "sessionDate");
    Objects.requireNonNull(startsAt, "startsAt");
    Objects.requireNonNull(endsAt, "endsAt");
    if (!endsAt.isAfter(startsAt)) {
      throw new IllegalArgumentException("La ventana debe terminar después de empezar");
    }
    if (arrivalDeadlineAt != null && arrivalDeadlineAt.isBefore(startsAt)) {
      throw new IllegalArgumentException("El plazo de llegada no puede ser anterior a la ventana");
    }
  }

  /** El instante pertenece a la ventana: [inicio, fin]. */
  public boolean contains(Instant instant) {
    return !instant.isBefore(startsAt) && !instant.isAfter(endsAt);
  }

  public Optional<Instant> arrivalDeadline() {
    return Optional.ofNullable(arrivalDeadlineAt);
  }
}
