package mx.saferoute.api.security;

import java.util.UUID;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.springframework.security.oauth2.jwt.Jwt;

/** Tutor autenticado de la petición: el claim sub del token de alcance guardian. */
public final class CurrentGuardian {

  private CurrentGuardian() {}

  public static GuardianId of(Jwt jwt) {
    return new GuardianId(UUID.fromString(jwt.getSubject()));
  }
}
