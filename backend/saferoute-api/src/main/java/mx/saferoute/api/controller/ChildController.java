package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import mx.saferoute.api.controller.dto.ChildResponse;
import mx.saferoute.api.controller.dto.CreateChildRequest;
import mx.saferoute.api.controller.dto.PairingCodeResponse;
import mx.saferoute.api.controller.dto.UpdateChildRequest;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.IssuedPairingCode;
import mx.saferoute.application.dto.UpdateChildCommand;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.springframework.http.CacheControl;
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
 * Perfil de los menores (RF-014), código de vinculación con QR (RF-015) y desvinculación del
 * dispositivo (RF-019), SDD §7.5.
 */
@RestController
@Tag(
    name = "children",
    description =
        "Perfil de los menores, código de vinculación y desvinculación (RF-014, RF-015, RF-019)")
@RequestMapping("/api/v1")
public class ChildController {

  private final ChildService childService;

  public ChildController(ChildService childService) {
    this.childService = childService;
  }

  @GetMapping("/family-groups/{familyGroupId}/children")
  @Operation(
      operationId = "listChildren",
      summary = "List the family group's children",
      description = "Errores: FAM-001, FAM-004.")
  public List<ChildResponse> listChildren(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID familyGroupId) {
    return childService
        .listChildren(CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId))
        .orElseThrow()
        .stream()
        .map(ChildResponse::from)
        .toList();
  }

  /** Alta de un menor; exige correo verificado y consentimiento child_location. */
  @PostMapping("/family-groups/{familyGroupId}/children")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      operationId = "createChild",
      summary = "Create a child profile",
      description =
          "Responde 201 con Location (RF-014). Errores: VAL-001, FAM-001, FAM-004, AUT-002 (correo sin verificar), PRV-001 (falta consentimiento child_location).")
  public ResponseEntity<ChildResponse> createChild(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @Valid @RequestBody CreateChildRequest request) {
    ChildView child =
        childService
            .createChild(
                CurrentGuardian.of(jwt),
                new FamilyGroupId(familyGroupId),
                new CreateChildCommand(request.displayName(), request.birthYear()))
            .orElseThrow();
    return ResponseEntity.created(URI.create("/api/v1/children/" + child.childId().value()))
        .body(ChildResponse.from(child));
  }

  @GetMapping("/children/{childId}")
  @Operation(
      operationId = "getChild",
      summary = "Get a child profile",
      description = "Errores: CHD-001, FAM-004.")
  public ChildResponse getChild(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
    return ChildResponse.from(
        childService.getChild(CurrentGuardian.of(jwt), new ChildId(childId)).orElseThrow());
  }

  @PatchMapping("/children/{childId}")
  @Operation(
      operationId = "updateChild",
      summary = "Partially update a child profile",
      description =
          "Un campo ausente conserva su valor; clearBirthYear borra el año. Errores: VAL-001, CHD-001, FAM-004.")
  public ChildResponse updateChild(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID childId,
      @Valid @RequestBody UpdateChildRequest request) {
    UpdateChildCommand command =
        new UpdateChildCommand(
            request.displayName(),
            request.birthYear(),
            Boolean.TRUE.equals(request.clearBirthYear()));
    return ChildResponse.from(
        childService
            .updateChild(CurrentGuardian.of(jwt), new ChildId(childId), command)
            .orElseThrow());
  }

  /** Baja del menor (solo el tutor principal): el borrado físico corre en el Worker (RF-063). */
  @DeleteMapping("/children/{childId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "removeChild",
      summary = "Remove a child and schedule the erasure of their data",
      description =
          "Solo el tutor principal; responde 204 (RF-014, RF-063). Errores: CHD-001, FAM-003, FAM-004.")
  public ResponseEntity<Void> removeChild(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
    childService.removeChild(CurrentGuardian.of(jwt), new ChildId(childId)).orElseThrow();
    return ResponseEntity.noContent().build();
  }

  /**
   * RF-015: código de 6 dígitos válido 15 minutos, con el contenido y la imagen del QR. La
   * respuesta es una credencial: no se guarda en cachés.
   */
  @PostMapping("/children/{childId}/pairing-codes")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      operationId = "issuePairingCode",
      summary = "Issue a 6-digit pairing code with its QR image",
      description =
          "Válido 15 minutos, de un solo uso; invalida el anterior (RF-015). Cache-Control: no-store. Errores: CHD-001, FAM-004.")
  public ResponseEntity<PairingCodeResponse> issuePairingCode(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
    IssuedPairingCode issued =
        childService.issuePairingCode(CurrentGuardian.of(jwt), new ChildId(childId)).orElseThrow();
    return ResponseEntity.status(HttpStatus.CREATED)
        .cacheControl(CacheControl.noStore())
        .body(
            new PairingCodeResponse(
                issued.pairingCode(), issued.expiresAt(), issued.qrContent(), issued.qrImage()));
  }

  /** RF-019: cualquier tutor del grupo desvincula el dispositivo; idempotente. */
  @DeleteMapping("/children/{childId}/device")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "unpairDevice",
      summary = "Unpair the child's device",
      description = "Responde 204 aunque no haya dispositivo (RF-019). Errores: CHD-001, FAM-004.")
  public ResponseEntity<Void> unpairDevice(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
    childService.unpairDevice(CurrentGuardian.of(jwt), new ChildId(childId)).orElseThrow();
    return ResponseEntity.noContent().build();
  }
}
