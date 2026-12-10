package mx.saferoute.domain.model.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.junit.jupiter.api.Test;

class NotificationTest {

  private final Instant now = Instant.parse("2026-11-09T14:00:00Z");

  private Notification pending() {
    return Notification.pending(
        SafetyEventId.newId(), GuardianId.newId(), NotificationPriority.HIGH);
  }

  @Test
  void registerFailure_errorTransitorio_reintentaHastaAgotarLosIntentos() {
    Notification notification = pending();

    for (int attempt = 1; attempt < Notification.MAX_ATTEMPTS; attempt++) {
      assertThat(notification.registerFailure("INT-001", true)).isTrue();
    }

    assertThat(notification.registerFailure("INT-001", true)).isFalse();
    assertThat(notification.status()).isEqualTo(NotificationStatus.FAILED);
  }

  @Test
  void registerFailure_errorPermanente_fallaSinReintentar() {
    Notification notification = pending();

    assertThat(notification.registerFailure("NTF-001", false)).isFalse();
    assertThat(notification.status()).isEqualTo(NotificationStatus.FAILED);
  }

  @Test
  void markSent_notificacionYaEnviada_noCambiaElPrimerEnvio() {
    Notification notification = pending();
    notification.markSent("msg-1", now);

    notification.markSent("msg-2", now.plusSeconds(10));

    assertThat(notification.providerMessageId()).contains("msg-1");
    assertThat(notification.isDispatchable()).isFalse();
  }
}
