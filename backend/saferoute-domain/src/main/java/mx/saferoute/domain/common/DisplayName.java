package mx.saferoute.domain.common;

import mx.saferoute.domain.error.Errors;

/** Nombre visible de una persona o alias de un menor: 1 a 50 caracteres sin espacios sobrantes. */
public record DisplayName(String value) {

  public static final int MAX_LENGTH = 50;

  public DisplayName {
    if (value == null
        || value.isBlank()
        || !value.equals(value.strip())
        || value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException("Nombre visible inválido");
    }
  }

  public static Result<DisplayName> of(String raw) {
    String candidate = raw == null ? "" : raw.strip();
    if (candidate.isEmpty() || candidate.length() > MAX_LENGTH) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "El nombre debe tener entre 1 y " + MAX_LENGTH + " caracteres"));
    }
    return Result.success(new DisplayName(candidate));
  }
}
