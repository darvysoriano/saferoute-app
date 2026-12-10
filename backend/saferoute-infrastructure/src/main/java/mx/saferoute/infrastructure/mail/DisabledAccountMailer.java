package mx.saferoute.infrastructure.mail;

import java.time.Instant;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.guardian.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sustituto cuando no hay SMTP configurado (spring.mail.host). No envía nada y no registra el token
 * (RNF-SEG-08); solo advierte que el correo no salió.
 */
public final class DisabledAccountMailer implements AccountMailer {

  private static final Logger LOG = LoggerFactory.getLogger(DisabledAccountMailer.class);

  @Override
  public void sendEmailVerification(
      Email to, DisplayName name, String rawToken, Instant expiresAt) {
    LOG.warn("Correo de verificación no enviado: falta configurar spring.mail.host");
  }

  @Override
  public void sendPasswordReset(Email to, DisplayName name, String rawToken, Instant expiresAt) {
    LOG.warn("Correo de recuperación no enviado: falta configurar spring.mail.host");
  }
}
