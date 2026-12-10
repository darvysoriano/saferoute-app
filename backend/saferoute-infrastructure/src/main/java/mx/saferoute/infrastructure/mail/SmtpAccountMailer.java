package mx.saferoute.infrastructure.mail;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.infrastructure.config.SafeRouteMailProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/** Correos de la cuenta por SMTP (Mailpit en local). Texto en español, sin datos del menor. */
public final class SmtpAccountMailer implements AccountMailer {

  private final JavaMailSender mailSender;
  private final SafeRouteMailProperties properties;

  public SmtpAccountMailer(JavaMailSender mailSender, SafeRouteMailProperties properties) {
    this.mailSender = mailSender;
    this.properties = properties;
  }

  @Override
  public void sendEmailVerification(
      Email to, DisplayName name, String rawToken, Instant expiresAt) {
    send(
        to,
        "Confirma tu correo en SafeRoute",
        "Hola "
            + name.value()
            + ":\n\nPara confirmar tu correo, abre este enlace desde tu teléfono:\n"
            + link(properties.verificationLinkBase(), rawToken)
            + "\n\nEl enlace vence en 24 horas. Si no creaste una cuenta en SafeRoute, ignora este correo.");
  }

  @Override
  public void sendPasswordReset(Email to, DisplayName name, String rawToken, Instant expiresAt) {
    send(
        to,
        "Restablece tu contraseña de SafeRoute",
        "Hola "
            + name.value()
            + ":\n\nPara elegir una contraseña nueva, abre este enlace desde tu teléfono:\n"
            + link(properties.passwordResetLinkBase(), rawToken)
            + "\n\nEl enlace vence en 60 minutos y solo se puede usar una vez. Si no lo pediste,"
            + " ignora este correo: tu contraseña no cambia.");
  }

  private void send(Email to, String subject, String text) {
    SimpleMailMessage message = new SimpleMailMessage();
    message.setFrom(properties.from());
    message.setTo(to.value());
    message.setSubject(subject);
    message.setText(text);
    mailSender.send(message);
  }

  private static String link(String base, String rawToken) {
    return base + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
  }
}
