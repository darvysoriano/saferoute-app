package mx.saferoute.app.shared.ui;

import androidx.annotation.StringRes;
import mx.saferoute.app.R;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import org.jspecify.annotations.Nullable;

/**
 * Mensaje para el tutor según el código del catálogo (SDD §7.1) o, si no lo hay, según el tipo de
 * error. Nunca muestra el detalle técnico.
 */
public final class ErrorMessages {

  private ErrorMessages() {}

  @StringRes
  public static int of(Outcome<?> outcome) {
    LoadError error = outcome.error();
    return of(error == null ? LoadError.SERVER : error, outcome.problemCode());
  }

  @StringRes
  public static int of(LoadError error, @Nullable String problemCode) {
    if (problemCode != null) {
      switch (problemCode) {
        case "AUT-001":
          return R.string.error_credentials;
        case "AUT-002":
          return R.string.error_email_not_verified;
        case "AUT-004":
          return R.string.error_email_taken;
        case "AUT-005":
          return R.string.error_too_many_attempts;
        case "AUT-006":
          return R.string.error_link_invalid;
        case "AUT-007":
          return R.string.error_reauthenticate;
        case "PRV-001":
          return R.string.error_consent_required;
        case "FAM-002":
          return R.string.error_invitation_expired;
        case "FAM-003":
          return R.string.error_owner_only;
        case "DEV-001":
          return R.string.error_pairing_code;
        case "DST-002":
          return R.string.error_destination_limit;
        case "DST-003":
          return R.string.error_expected_outside_window;
        default:
          break;
      }
    }
    return LoadErrorMessages.of(error);
  }
}
