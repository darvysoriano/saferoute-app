package mx.saferoute.application.dto;

import java.util.Objects;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Resultado de un registro o inicio de sesión.
 *
 * @param familyGroupId grupo creado en el registro; nulo en un inicio de sesión
 */
public record AuthenticationResult(
    GuardianId guardianId,
    @Nullable FamilyGroupId familyGroupId,
    boolean isEmailVerified,
    boolean isNewAccount,
    TokenPair tokens) {

  public AuthenticationResult {
    Objects.requireNonNull(guardianId, "guardianId");
    Objects.requireNonNull(tokens, "tokens");
  }
}
