package mx.saferoute.application.port;

import java.util.Optional;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Identidades externas vinculadas a un tutor (RF-002). */
public interface ExternalLoginRepository {

  Optional<GuardianId> findGuardianId(String provider, String subject);

  void link(GuardianId guardianId, String provider, String subject);
}
