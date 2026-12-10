package mx.saferoute.application.validation;

import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/**
 * Política de contraseñas (RF-005): al menos 8 caracteres, con letras y números. Se aplica en la
 * capa de aplicación porque la contraseña en claro nunca entra al dominio.
 */
public final class PasswordPolicy {

  public static final int MIN_LENGTH = 8;
  public static final int MAX_LENGTH = 128;

  private PasswordPolicy() {}

  public static Result<Void> check(String rawPassword) {
    if (rawPassword == null
        || rawPassword.length() < MIN_LENGTH
        || rawPassword.length() > MAX_LENGTH
        || rawPassword.codePoints().noneMatch(Character::isLetter)
        || rawPassword.codePoints().noneMatch(Character::isDigit)) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "La contraseña debe tener entre "
                  + MIN_LENGTH
                  + " y "
                  + MAX_LENGTH
                  + " caracteres, con letras y números"));
    }
    return Result.ok();
  }
}
