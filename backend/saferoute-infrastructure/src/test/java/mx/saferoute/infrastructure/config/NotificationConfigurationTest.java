package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.NoSuchFileException;
import mx.saferoute.infrastructure.push.LogPushSender;
import org.junit.jupiter.api.Test;

/** saferoute.push.provider (SDD §10.6): fcm sin credenciales falla al arrancar, no en silencio. */
class NotificationConfigurationTest {

  private final NotificationConfiguration configuration = new NotificationConfiguration();

  @Test
  void pushSender_proveedorLog_registraEnElLog() throws Exception {
    assertThat(configuration.pushSender("log", "")).isInstanceOf(LogPushSender.class);
  }

  @Test
  void pushSender_fcmSinCredenciales_fallaAlArrancar() {
    assertThatThrownBy(() -> configuration.pushSender("fcm", " "))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("firebase-credentials-path");
    assertThatThrownBy(() -> configuration.pushSender("fcm", "/no/existe/firebase.json"))
        .isInstanceOf(NoSuchFileException.class);
  }
}
