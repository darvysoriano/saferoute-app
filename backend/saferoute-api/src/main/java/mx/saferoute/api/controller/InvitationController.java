package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mx.saferoute.api.controller.dto.FamilyGroupSummaryResponse;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.service.FamilyService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aceptación de invitaciones (RF-011, SDD §7.4). */
@RestController
@Tag(name = "invitations", description = "Aceptación de invitaciones (RF-011)")
@RequestMapping("/api/v1/invitations")
public class InvitationController {

  private final FamilyService familyService;

  public InvitationController(FamilyService familyService) {
    this.familyService = familyService;
  }

  /** Une al tutor autenticado al grupo como secundario; vencida o usada responde 410 FAM-002. */
  @PostMapping("/{token}/accept")
  @Operation(
      operationId = "acceptInvitation",
      summary = "Accept an invitation and join the family group",
      description = "Errores: FAM-002 (vencida, usada o desconocida).")
  public FamilyGroupSummaryResponse accept(
      @AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
    return FamilyGroupSummaryResponse.from(
        familyService.acceptInvitation(CurrentGuardian.of(jwt), token).orElseThrow());
  }
}
