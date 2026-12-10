package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Tokens de verificación de correo y de recuperación de contraseña (RF-003, RF-004). */
public interface AccountTokenStore {

  void save(AccountToken token);

  /** Busca por hash entre los tokens no invalidados, usados o no. */
  Optional<AccountToken> findByHash(AccountTokenPurpose purpose, String tokenHash);

  void markUsed(UUID accountTokenId, Instant usedAt);

  /** Invalida los tokens pendientes del tutor para ese propósito: solo el último es válido. */
  void invalidatePending(GuardianId guardianId, AccountTokenPurpose purpose);
}
