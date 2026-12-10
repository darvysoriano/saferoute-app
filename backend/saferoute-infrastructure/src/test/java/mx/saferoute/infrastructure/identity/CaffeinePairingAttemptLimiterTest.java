package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** QA-FAM-08: cinco fallos en 15 minutos bloquean al cliente; el sexto intento se rechaza. */
@Tag("RF-015")
class CaffeinePairingAttemptLimiterTest {

  private static final Instant T0 = Instant.parse("2026-11-09T12:00:00Z");

  private final CaffeinePairingAttemptLimiter limiter =
      new CaffeinePairingAttemptLimiter(5, Duration.ofMinutes(15));

  private void fail(String client, int times, Instant at) {
    for (int i = 0; i < times; i++) {
      limiter.recordFailure(client, at);
    }
  }

  @Test
  void isBlocked_cincoFallosDentroDeLaVentana_bloqueaSoloAEseCliente() {
    fail("10.0.0.1", 4, T0);
    assertThat(limiter.isBlocked("10.0.0.1", T0)).isFalse();

    fail("10.0.0.1", 1, T0.plus(Duration.ofMinutes(14)));

    assertThat(limiter.isBlocked("10.0.0.1", T0.plus(Duration.ofMinutes(14)))).isTrue();
    assertThat(limiter.isBlocked("10.0.0.2", T0)).isFalse();
  }

  @Test
  void isBlocked_alCerrarLaVentana_seDesbloqueaYCuentaDeNuevo() {
    fail("10.0.0.1", 5, T0);

    Instant later = T0.plus(Duration.ofMinutes(15));
    assertThat(limiter.isBlocked("10.0.0.1", later)).isFalse();
    fail("10.0.0.1", 1, later);
    assertThat(limiter.isBlocked("10.0.0.1", later)).isFalse();
  }

  @Test
  void reset_trasUnCanjeExitoso_borraLosFallos() {
    fail("10.0.0.1", 5, T0);

    limiter.reset("10.0.0.1");

    assertThat(limiter.isBlocked("10.0.0.1", T0)).isFalse();
  }
}
