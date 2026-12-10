package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("RF-001")
@Tag("RF-004")
class Argon2PasswordHasherTest {

  private final Argon2PasswordHasher hasher = new Argon2PasswordHasher();

  @Test
  void hash_contrasena_usaArgon2idSinGuardarElTextoPlano() {
    String hash = hasher.hash("Escuela2026");

    assertThat(hash).startsWith("$argon2id$").doesNotContain("Escuela2026");
  }

  @Test
  void hash_mismaContrasenaDosVeces_usaSalesDistintas() {
    assertThat(hasher.hash("Escuela2026")).isNotEqualTo(hasher.hash("Escuela2026"));
  }

  @Test
  void matches_contrasenaCorrectaEIncorrecta_distingueAmbas() {
    String hash = hasher.hash("Escuela2026");

    assertThat(hasher.matches("Escuela2026", hash)).isTrue();
    assertThat(hasher.matches("escuela2026", hash)).isFalse();
  }
}
