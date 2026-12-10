package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("RF-003")
@Tag("RF-004")
class Sha256OpaqueTokenGeneratorTest {

  private final Sha256OpaqueTokenGenerator generator = new Sha256OpaqueTokenGenerator();

  @Test
  void generate_milTokens_sonDistintosYSeguroParaUrl() {
    Set<String> tokens = new HashSet<>();
    for (int i = 0; i < 1_000; i++) {
      tokens.add(generator.generate());
    }

    assertThat(tokens).hasSize(1_000).allMatch(token -> token.matches("^[A-Za-z0-9_-]{43}$"));
  }

  @Test
  void hash_mismoToken_esDeterministaYEnHexadecimal() {
    String token = generator.generate();

    assertThat(generator.hash(token)).isEqualTo(generator.hash(token)).matches("^[0-9a-f]{64}$");
    assertThat(generator.hash("abc"))
        .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
  }
}
