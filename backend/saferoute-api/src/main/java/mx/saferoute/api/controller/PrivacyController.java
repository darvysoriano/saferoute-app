package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import mx.saferoute.api.controller.dto.PrivacyNoticeResponse;
import mx.saferoute.application.service.ProfileService;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.error.SemanticException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aviso de privacidad vigente, público para mostrarlo antes del registro (SDD §7.9; RF-060). */
@RestController
@Tag(name = "privacy", description = "Aviso de privacidad y consentimiento")
public class PrivacyController {

  private final ProfileService profileService;

  public PrivacyController(ProfileService profileService) {
    this.profileService = profileService;
  }

  @GetMapping("/api/v1/privacy/notice")
  @SecurityRequirements
  @Operation(
      operationId = "getPrivacyNotice",
      summary = "Get the current privacy notice",
      description = "Errores: INF-001 si no hay ningún aviso publicado.")
  public PrivacyNoticeResponse notice() {
    return PrivacyNoticeResponse.from(
        profileService
            .currentNotice()
            .orElseThrow(() ->
                new SemanticException(
                    Errors.Infrastructure.DATABASE_UNAVAILABLE.withDescription(
                        "No hay aviso de privacidad publicado"))));
  }
}
