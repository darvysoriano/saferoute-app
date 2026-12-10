package mx.saferoute.infrastructure.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.infrastructure.config.SafeRouteMailProperties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@Tag("RF-003")
@Tag("RF-004")
class SmtpAccountMailerTest {

  private final JavaMailSender sender = mock(JavaMailSender.class);
  private final SmtpAccountMailer mailer =
      new SmtpAccountMailer(
          sender,
          new SafeRouteMailProperties(
              "SafeRoute <no-reply@saferoute.local>",
              "saferoute://auth/verify-email?token=",
              "saferoute://auth/reset-password?token="));

  private SimpleMailMessage sentMessage() {
    ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(sender).send(captor.capture());
    return captor.getValue();
  }

  @Test
  void sendEmailVerification_tutor_enviaEnlaceDeVerificacionConElToken() {
    mailer.sendEmailVerification(
        new Email("laura@example.com"), new DisplayName("Laura"), "abc_DEF-123", Instant.EPOCH);

    SimpleMailMessage message = sentMessage();
    assertThat(message.getTo()).containsExactly("laura@example.com");
    assertThat(message.getFrom()).isEqualTo("SafeRoute <no-reply@saferoute.local>");
    assertThat(message.getText())
        .contains("Hola Laura")
        .contains("saferoute://auth/verify-email?token=abc_DEF-123")
        .contains("24 horas");
  }

  @Test
  void sendPasswordReset_tutor_enviaEnlaceDeRecuperacion() {
    mailer.sendPasswordReset(
        new Email("laura@example.com"), new DisplayName("Laura"), "tok", Instant.EPOCH);

    assertThat(sentMessage().getText())
        .contains("saferoute://auth/reset-password?token=tok")
        .contains("60 minutos");
  }
}
