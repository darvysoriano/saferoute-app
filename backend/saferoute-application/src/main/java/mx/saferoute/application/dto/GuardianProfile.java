package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.List;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Perfil del tutor (GET /me): datos de la cuenta y consentimientos vigentes. {@code
 * pendingConsents} son los alcances sin aceptar en la versión vigente del aviso (RF-061).
 */
public record GuardianProfile(
    GuardianId guardianId,
    String email,
    String displayName,
    @Nullable String phoneNumber,
    boolean isEmailVerified,
    @Nullable String currentNoticeVersion,
    List<ConsentView> consents,
    List<ConsentScope> pendingConsents) {

  public GuardianProfile {
    consents = List.copyOf(consents);
    pendingConsents = List.copyOf(pendingConsents);
  }

  public record ConsentView(ConsentScope scope, String privacyNoticeVersion, Instant grantedAt) {}
}
