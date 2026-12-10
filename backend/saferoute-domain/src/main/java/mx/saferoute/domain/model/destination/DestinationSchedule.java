package mx.saferoute.domain.model.destination;

import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import org.jspecify.annotations.Nullable;

/**
 * Horario de vigilancia de un destino: recurrencia, ventana y hora esperada opcional (RF-023,
 * RF-024). Entidad del agregado Destination. Un horario reemplazado se desactiva, no se borra,
 * porque sus sesiones lo referencian.
 */
public final class DestinationSchedule {

  private final DestinationScheduleId id;
  private final Recurrence recurrence;
  private final LocalTime windowStart;
  private final LocalTime windowEnd;
  private final @Nullable LocalTime expectedArrival;
  private final ToleranceMinutes tolerance;
  private boolean isActive;

  private DestinationSchedule(
      DestinationScheduleId id,
      Recurrence recurrence,
      LocalTime windowStart,
      LocalTime windowEnd,
      @Nullable LocalTime expectedArrival,
      ToleranceMinutes tolerance,
      boolean isActive) {
    this.id = Objects.requireNonNull(id, "id");
    this.recurrence = Objects.requireNonNull(recurrence, "recurrence");
    this.windowStart = Objects.requireNonNull(windowStart, "windowStart");
    this.windowEnd = Objects.requireNonNull(windowEnd, "windowEnd");
    this.expectedArrival = expectedArrival;
    this.tolerance = Objects.requireNonNull(tolerance, "tolerance");
    this.isActive = isActive;
  }

  /**
   * Define un horario. La ventana debe terminar después de empezar (VAL-001) y la hora esperada
   * debe estar dentro de la ventana (DST-003).
   */
  public static Result<DestinationSchedule> define(
      Recurrence recurrence,
      LocalTime windowStart,
      LocalTime windowEnd,
      @Nullable LocalTime expectedArrival,
      ToleranceMinutes tolerance) {
    if (!windowEnd.isAfter(windowStart)) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "La ventana de vigilancia debe terminar después de empezar"));
    }
    if (expectedArrival != null
        && (expectedArrival.isBefore(windowStart) || expectedArrival.isAfter(windowEnd))) {
      return Result.failure(Errors.Destination.EXPECTED_ARRIVAL_OUTSIDE_WINDOW);
    }
    return Result.success(
        new DestinationSchedule(
            DestinationScheduleId.newId(),
            recurrence,
            windowStart,
            windowEnd,
            expectedArrival,
            tolerance,
            true));
  }

  /** Reconstruye el horario desde persistencia. */
  public static DestinationSchedule rehydrate(
      DestinationScheduleId id,
      Recurrence recurrence,
      LocalTime windowStart,
      LocalTime windowEnd,
      @Nullable LocalTime expectedArrival,
      ToleranceMinutes tolerance,
      boolean isActive) {
    return new DestinationSchedule(
        id, recurrence, windowStart, windowEnd, expectedArrival, tolerance, isActive);
  }

  void deactivate() {
    isActive = false;
  }

  public DestinationScheduleId id() {
    return id;
  }

  public Recurrence recurrence() {
    return recurrence;
  }

  public LocalTime windowStart() {
    return windowStart;
  }

  public LocalTime windowEnd() {
    return windowEnd;
  }

  public Optional<LocalTime> expectedArrival() {
    return Optional.ofNullable(expectedArrival);
  }

  public ToleranceMinutes tolerance() {
    return tolerance;
  }

  public boolean isActive() {
    return isActive;
  }
}
