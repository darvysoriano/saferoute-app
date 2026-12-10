package mx.saferoute.application.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** RF-005: al menos 8 caracteres con letras y números (QA-AUT-03). */
@Tag("RF-005")
class PasswordPolicyTest {

  @ParameterizedTest(name = "\"{0}\" → {1}")
  @CsvSource({
    "abc12, false",
    "abcdefgh, false",
    "12345678, false",
    "Escuela2026, true",
    "contraseña1, true",
    "a1234567, true"
  })
  void check_contrasena_cumpleLaPoliticaSoloConLetrasYNumeros(String password, boolean isValid) {
    assertThat(PasswordPolicy.check(password).isSuccess()).isEqualTo(isValid);
  }
}
