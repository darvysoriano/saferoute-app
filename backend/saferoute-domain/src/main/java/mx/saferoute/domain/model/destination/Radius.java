package mx.saferoute.domain.model.destination;

import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/** Radio de la geocerca en metros: 100 a 1 000, 150 por defecto (RF-021). */
public record Radius(int meters) {

  public static final int MIN_METERS = 100;
  public static final int MAX_METERS = 1000;
  public static final Radius DEFAULT = new Radius(150);

  public Radius {
    if (meters < MIN_METERS || meters > MAX_METERS) {
      throw new IllegalArgumentException("Radio fuera de rango: " + meters);
    }
  }

  public static Result<Radius> of(int meters) {
    if (meters < MIN_METERS || meters > MAX_METERS) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "El radio debe estar entre " + MIN_METERS + " y " + MAX_METERS + " metros"));
    }
    return Result.success(new Radius(meters));
  }
}
