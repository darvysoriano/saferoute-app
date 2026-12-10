package mx.saferoute.application.port;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Persistencia del agregado Guardian, incluidos sus consentimientos. */
public interface GuardianRepository {

  Optional<Guardian> findById(GuardianId guardianId);

  Optional<Guardian> findByEmail(Email email);

  boolean existsByEmail(Email email);

  /** Tutores existentes entre los indicados; los inexistentes se omiten. */
  List<Guardian> findAllById(Collection<GuardianId> guardianIds);

  void save(Guardian guardian);
}
