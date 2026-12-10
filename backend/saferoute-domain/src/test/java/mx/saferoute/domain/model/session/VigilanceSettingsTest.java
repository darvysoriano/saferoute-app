package mx.saferoute.domain.model.session;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class VigilanceSettingsTest {

  private final VigilanceSettings settings = VigilanceSettings.defaults();
  private final Instant receivedAt = Instant.parse("2026-11-09T14:00:00Z");

  @Test
  void effectiveOccurredAt_relojAdelantadoMasDeDosMinutos_usaLaHoraDeRecepcion() {
    assertThat(settings.effectiveOccurredAt(receivedAt.plusSeconds(180), receivedAt))
        .isEqualTo(receivedAt);
  }

  @Test
  void effectiveOccurredAt_eventoDiferido_conservaLaHoraReportada() {
    Instant reported = receivedAt.minusSeconds(1_800);

    assertThat(settings.effectiveOccurredAt(reported, receivedAt)).isEqualTo(reported);
  }
}
