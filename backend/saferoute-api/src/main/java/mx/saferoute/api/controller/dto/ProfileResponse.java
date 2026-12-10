package mx.saferoute.api.controller.dto;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import mx.saferoute.application.dto.GuardianProfile;
import org.jspecify.annotations.Nullable;

/**
 * Perfil del tutor (GET /me). {@code pendingConsents} lista los alcances (terms, child_location)
 * que faltan en la versión vigente del aviso: la app los pide antes de continuar (RF-061).
 */
public record ProfileResponse(
    UUID guardianId,
    String email,
    String displayName,
    @Nullable String phoneNumber,
    boolean isEmailVerified,
    @Nullable String currentPrivacyNoticeVersion,
    List<Consent> consents,
    List<String> pendingConsents) {

  public record Consent(String scope, String privacyNoticeVersion, Instant grantedAt) {}

  public static ProfileResponse from(GuardianProfile profile) {
    return new ProfileResponse(
        profile.guardianId().value(),
        profile.email(),
        profile.displayName(),
        profile.phoneNumber(),
        profile.isEmailVerified(),
        profile.currentNoticeVersion(),
        profile.consents().stream()
            .map(consent ->
                new Consent(
                    consent.scope().name().toLowerCase(Locale.ROOT),
                    consent.privacyNoticeVersion(),
                    consent.grantedAt()))
            .toList(),
        profile.pendingConsents().stream()
            .map(scope -> scope.name().toLowerCase(Locale.ROOT))
            .toList());
  }
}
