package mx.saferoute.domain.model.guardian;

import java.util.Locale;
import java.util.regex.Pattern;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/** Correo electrónico normalizado en minúsculas (restricción ck_guardian_email_lowercase). */
public record Email(String value) {

  public static final int MAX_LENGTH = 500;
  private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  public Email {
    if (value == null
        || value.length() > MAX_LENGTH
        || !value.equals(value.toLowerCase(Locale.ROOT))
        || !FORMAT.matcher(value).matches()) {
      throw new IllegalArgumentException("Correo inválido");
    }
  }

  public static Result<Email> of(String raw) {
    String candidate = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
    if (candidate.length() > MAX_LENGTH || !FORMAT.matcher(candidate).matches()) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("Correo con formato inválido"));
    }
    return Result.success(new Email(candidate));
  }
}
