package mx.saferoute.domain.model.guardian;

import java.util.regex.Pattern;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/** Teléfono en formato E.164 (restricción ck_guardian_phone_number_e164). */
public record PhoneNumber(String value) {

  private static final Pattern E164 = Pattern.compile("^\\+[1-9][0-9]{7,14}$");

  public PhoneNumber {
    if (value == null || !E164.matcher(value).matches()) {
      throw new IllegalArgumentException("Teléfono no está en formato E.164");
    }
  }

  public static Result<PhoneNumber> of(String raw) {
    String candidate = raw == null ? "" : raw.strip();
    if (!E164.matcher(candidate).matches()) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("Teléfono fuera del formato E.164"));
    }
    return Result.success(new PhoneNumber(candidate));
  }
}
