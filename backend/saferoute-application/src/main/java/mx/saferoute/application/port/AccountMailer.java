package mx.saferoute.application.port;

import java.time.Instant;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.guardian.Email;

/** Correos de la cuenta. El token viaja solo en el enlace del correo; nunca se registra en logs. */
public interface AccountMailer {

  void sendEmailVerification(Email to, DisplayName name, String rawToken, Instant expiresAt);

  void sendPasswordReset(Email to, DisplayName name, String rawToken, Instant expiresAt);
}
