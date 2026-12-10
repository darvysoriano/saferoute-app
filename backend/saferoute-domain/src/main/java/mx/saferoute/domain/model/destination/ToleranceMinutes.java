package mx.saferoute.domain.model.destination;

import java.time.Duration;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/** Tolerancia tras la hora esperada antes de alertar la no llegada: 5 a 60 minutos (RF-034). */
public record ToleranceMinutes(int minutes) {

  public static final int MIN = 5;
  public static final int MAX = 60;
  public static final ToleranceMinutes DEFAULT = new ToleranceMinutes(15);

  public ToleranceMinutes {
    if (minutes < MIN || minutes > MAX) {
      throw new IllegalArgumentException("Tolerancia fuera de rango: " + minutes);
    }
  }

  public static Result<ToleranceMinutes> of(int minutes) {
    if (minutes < MIN || minutes > MAX) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "La tolerancia debe estar entre " + MIN + " y " + MAX + " minutos"));
    }
    return Result.success(new ToleranceMinutes(minutes));
  }

  public Duration asDuration() {
    return Duration.ofMinutes(minutes);
  }
}
