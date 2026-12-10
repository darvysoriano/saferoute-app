package mx.saferoute.domain.model.child;

import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/** Año de nacimiento opcional del menor (restricción ck_child_birth_year). */
public record BirthYear(int value) {

  public static final int MIN = 2000;
  public static final int MAX = 2100;

  public BirthYear {
    if (value < MIN || value > MAX) {
      throw new IllegalArgumentException("Año de nacimiento fuera de rango: " + value);
    }
  }

  public static Result<BirthYear> of(int value) {
    if (value < MIN || value > MAX) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("Año de nacimiento fuera de rango"));
    }
    return Result.success(new BirthYear(value));
  }
}
