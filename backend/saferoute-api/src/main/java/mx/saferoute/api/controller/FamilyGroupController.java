package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import mx.saferoute.api.controller.dto.CreateInvitationRequest;
import mx.saferoute.api.controller.dto.FamilyGroupDetailResponse;
import mx.saferoute.api.controller.dto.FamilyGroupSummaryResponse;
import mx.saferoute.api.controller.dto.InvitationResponse;
import mx.saferoute.api.controller.dto.RenameFamilyGroupRequest;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.dto.IssuedInvitation;
import mx.saferoute.application.service.FamilyService;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Grupo familiar, invitaciones, revocación y menores de un grupo (SDD §7.4, §7.5; RF-011 a RF-014).
 * Un resultado fallido del caso de uso se lanza como SemanticException y lo traduce el manejador
 * global a problem+json.
 */
@RestController
@Tag(
    name = "family-groups",
    description = "Grupo familiar, invitaciones y revocación (RF-010 a RF-013)")
@RequestMapping("/api/v1/family-groups")
public class FamilyGroupController {

  private final FamilyService familyService;
  private final String invitationLinkBase;

  public FamilyGroupController(
      FamilyService familyService,
      @Value("${saferoute.family.invitation-link-base:saferoute://invitations/accept?token=}")
          String invitationLinkBase) {
    this.familyService = familyService;
    this.invitationLinkBase = invitationLinkBase;
  }

  /** RF-013: grupos del tutor. */
  @GetMapping
  @Operation(
      operationId = "listFamilyGroups",
      summary = "List the guardian's family groups",
      description = "Grupos en los que el tutor está activo, con su rol (RF-013).")
  public List<FamilyGroupSummaryResponse> listGroups(@AuthenticationPrincipal Jwt jwt) {
    return familyService.listGroups(CurrentGuardian.of(jwt)).stream()
        .map(FamilyGroupSummaryResponse::from)
        .toList();
  }

  @GetMapping("/{familyGroupId}")
  @Operation(
      operationId = "getFamilyGroup",
      summary = "Get a family group with its guardians and children",
      description = "Errores: FAM-001, FAM-004.")
  public FamilyGroupDetailResponse getGroup(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID familyGroupId) {
    return FamilyGroupDetailResponse.from(
        familyService
            .getGroup(CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId))
            .orElseThrow());
  }

  @PatchMapping("/{familyGroupId}")
  @Operation(
      operationId = "renameFamilyGroup",
      summary = "Rename a family group",
      description = "Solo el tutor principal. Errores: VAL-001, FAM-001, FAM-003, FAM-004.")
  public FamilyGroupDetailResponse renameGroup(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @Valid @RequestBody RenameFamilyGroupRequest request) {
    return FamilyGroupDetailResponse.from(
        familyService
            .renameGroup(CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId), request.name())
            .orElseThrow());
  }

  /** RF-011: invitación por enlace válida 7 días; solo el tutor principal. */
  @PostMapping("/{familyGroupId}/invitations")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      operationId = "createInvitation",
      summary = "Invite a guardian with a link valid for 7 days",
      description =
          "Solo el tutor principal; el token solo se devuelve aquí (RF-011). Errores: VAL-001, FAM-001, FAM-003, FAM-004.")
  public ResponseEntity<InvitationResponse> createInvitation(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @Valid @RequestBody(required = false) @Nullable CreateInvitationRequest request) {
    IssuedInvitation issued =
        familyService
            .createInvitation(
                CurrentGuardian.of(jwt),
                new FamilyGroupId(familyGroupId),
                request == null ? null : request.email())
            .orElseThrow();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(
            new InvitationResponse(
                issued.invitationId().value(),
                issued.familyGroupId().value(),
                issued.token(),
                invitationLinkBase + issued.token(),
                issued.expiresAt()));
  }

  /** RF-012: revocación de un tutor secundario; solo el tutor principal. */
  @DeleteMapping("/{familyGroupId}/members/{guardianId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "revokeMember",
      summary = "Revoke a secondary guardian",
      description = "Responde 204 (RF-012). Errores: FAM-001, FAM-003, FAM-004, FAM-005.")
  public ResponseEntity<Void> revokeMember(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @PathVariable UUID guardianId) {
    familyService
        .revokeMember(
            CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId), new GuardianId(guardianId))
        .orElseThrow();
    return ResponseEntity.noContent().build();
  }
}
