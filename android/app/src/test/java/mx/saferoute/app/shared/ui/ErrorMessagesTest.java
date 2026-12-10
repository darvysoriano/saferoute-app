package mx.saferoute.app.shared.ui;

import static org.junit.Assert.assertEquals;

import mx.saferoute.app.R;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import org.junit.Test;

/** Mensajes para el tutor por código del catálogo o tipo de error. */
public class ErrorMessagesTest {

  @Test
  public void codigosConocidos_tienenSuMensaje() {
    String[][] cases = {
      {"AUT-001"}, {"AUT-002"}, {"AUT-004"}, {"AUT-005"}, {"AUT-007"}, {"PRV-001"}, {"FAM-003"}, {"DEV-001"}, {"DST-002"}, {"DST-003"}
    };
    int[] expected = {
      R.string.error_credentials, R.string.error_email_not_verified, R.string.error_email_taken,
      R.string.error_too_many_attempts, R.string.error_reauthenticate, R.string.error_consent_required,
      R.string.error_owner_only, R.string.error_pairing_code, R.string.error_destination_limit,
      R.string.error_expected_outside_window
    };
    for (int i = 0; i < cases.length; i++) {
      assertEquals(cases[i][0], expected[i], ErrorMessages.of(LoadError.INVALID_REQUEST, cases[i][0]));
    }
  }

  @Test
  public void sinCodigo_usaElTipoDeError() {
    assertEquals(R.string.error_server, ErrorMessages.of(LoadError.SERVER, "XYZ-999"));
    assertEquals(R.string.error_offline, ErrorMessages.of(Outcome.failure(LoadError.OFFLINE, null)));
    assertEquals(R.string.error_server, ErrorMessages.of(Outcome.success("x")));
    assertEquals(R.string.error_session, LoadErrorMessages.of(LoadError.UNAUTHORIZED));
    assertEquals(R.string.error_not_available, LoadErrorMessages.of(LoadError.FORBIDDEN));
    assertEquals(R.string.error_not_available, LoadErrorMessages.of(LoadError.NOT_FOUND));
    assertEquals(R.string.error_invalid_request, LoadErrorMessages.of(LoadError.INVALID_REQUEST));
  }
}
