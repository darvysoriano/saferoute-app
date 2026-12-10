package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import mx.saferoute.application.service.AccountSettings;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/** Sin clave de firma configurada, solo dev arranca con una clave efímera (RNF-SEG-03). */
class JwtKeyGuardTest {

  private final SafeRouteSecurityProperties withoutKey =
      new SafeRouteSecurityProperties(null, "saferoute", null);

  @Test
  void prodSinClave_noArranca() {
    MockEnvironment prod = new MockEnvironment();
    prod.setActiveProfiles("prod");
    assertThatThrownBy(() ->
            new AccountConfiguration()
                .jwtTokenService(withoutKey, AccountSettings.defaults(), prod))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("jwt-signing-key-path");
  }

  @Test
  void devSinClave_usaClaveEfimera() throws Exception {
    MockEnvironment dev = new MockEnvironment();
    dev.setActiveProfiles("dev");
    assertThat(
            new AccountConfiguration().jwtTokenService(withoutKey, AccountSettings.defaults(), dev))
        .isNotNull();
  }
}
