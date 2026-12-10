package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("RF-015")
class SecurePairingCodeGeneratorTest {

  @Test
  void generate_milCodigos_sonDeSeisDigitosConCerosALaIzquierdaYVariados() {
    SecurePairingCodeGenerator generator = new SecurePairingCodeGenerator();
    Set<String> codes = new HashSet<>();
    for (int i = 0; i < 1_000; i++) {
      codes.add(generator.generate());
    }

    assertThat(codes).allMatch(code -> code.matches("^\\d{6}$")).hasSizeGreaterThan(990);
  }
}
