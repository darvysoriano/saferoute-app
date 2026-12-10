package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import mx.saferoute.api.controller.dto.DestinationRequest;
import mx.saferoute.api.controller.dto.DestinationResponse;
import mx.saferoute.api.controller.dto.DestinationStatusRequest;
import mx.saferoute.api.controller.dto.ScheduleRequest;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Destinos: geocercas con horarios de vigilancia (SDD §7.6, ETS §3.3; RF-020 a RF-028). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "destinations", description = "Geocercas con horarios de vigilancia (RF-020 a RF-028)")
public class DestinationController {

  private final DestinationService destinationService;

  public DestinationController(DestinationService destinationService) {
    this.destinationService = destinationService;
  }

  @GetMapping("/family-groups/{familyGroupId}/destinations")
  @Operation(
      operationId = "listDestinations",
      summary = "List the family group's destinations with their sync status",
      description = "Destinos no eliminados del grupo. Errores: FAM-001, FAM-004.")
  public List<DestinationResponse> listDestinations(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID familyGroupId) {
    return destinationService
        .listDestinations(CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId))
        .orElseThrow()
        .stream()
        .map(DestinationResponse::from)
        .toList();
  }

  @PostMapping("/family-groups/{familyGroupId}/destinations")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      operationId = "createDestination",
      summary = "Create a destination (circular geofence) with schedules",
      description =
          "Responde 201 con Location. Errores: VAL-001 (datos, menor ajeno o zona no IANA),"
              + " FAM-001, FAM-004, DST-002 (menor con 10 destinos activos), DST-003 (hora"
              + " esperada fuera de la ventana).")
  public ResponseEntity<DestinationResponse> createDestination(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @Valid @RequestBody DestinationRequest request) {
    DestinationView created =
        destinationService
            .createDestination(
                CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId), command(request))
            .orElseThrow();
    return ResponseEntity.created(
            URI.create("/api/v1/destinations/" + created.destinationId().value()))
        .body(DestinationResponse.from(created));
  }

  @GetMapping("/destinations/{destinationId}")
  @Operation(
      operationId = "getDestination",
      summary = "Get a destination",
      description = "Errores: DST-001, FAM-004.")
  public DestinationResponse getDestination(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID destinationId) {
    return DestinationResponse.from(
        destinationService
            .getDestination(CurrentGuardian.of(jwt), new DestinationId(destinationId))
            .orElseThrow());
  }

  @PutMapping("/destinations/{destinationId}")
  @Operation(
      operationId = "replaceDestination",
      summary = "Replace a destination, its children and schedules",
      description =
          "Los horarios anteriores se desactivan. Errores: VAL-001, DST-001, FAM-004, DST-002,"
              + " DST-003.")
  public DestinationResponse replaceDestination(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID destinationId,
      @Valid @RequestBody DestinationRequest request) {
    return DestinationResponse.from(
        destinationService
            .replaceDestination(
                CurrentGuardian.of(jwt), new DestinationId(destinationId), command(request))
            .orElseThrow());
  }

  @PatchMapping("/destinations/{destinationId}/status")
  @Operation(
      operationId = "changeDestinationStatus",
      summary = "Pause or resume a destination",
      description =
          "Reanudar vuelve a contar para el límite. Errores: VAL-001, DST-001, FAM-004, DST-002.")
  public DestinationResponse changeStatus(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID destinationId,
      @Valid @RequestBody DestinationStatusRequest request) {
    return DestinationResponse.from(
        destinationService
            .changeStatus(
                CurrentGuardian.of(jwt), new DestinationId(destinationId), request.status())
            .orElseThrow());
  }

  @DeleteMapping("/destinations/{destinationId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "removeDestination",
      summary = "Remove a destination (logical delete)",
      description = "Responde 204. Errores: DST-001, FAM-004.")
  public ResponseEntity<Void> removeDestination(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID destinationId) {
    destinationService
        .removeDestination(CurrentGuardian.of(jwt), new DestinationId(destinationId))
        .orElseThrow();
    return ResponseEntity.noContent().build();
  }

  private static DestinationCommand command(DestinationRequest request) {
    return new DestinationCommand(
        request.name(),
        request.icon(),
        request.address(),
        Objects.requireNonNull(request.latitude()),
        Objects.requireNonNull(request.longitude()),
        request.radiusMeters(),
        request.timeZoneId(),
        Objects.requireNonNull(request.childIds()),
        Objects.requireNonNull(request.schedules()).stream()
            .map(DestinationController::schedule)
            .toList());
  }

  private static ScheduleCommand schedule(ScheduleRequest request) {
    return new ScheduleCommand(
        request.recurrenceType(),
        request.specificDate(),
        request.daysOfWeek(),
        LocalTime.parse(Objects.requireNonNull(request.windowStartTime())),
        LocalTime.parse(Objects.requireNonNull(request.windowEndTime())),
        time(request.expectedArrivalTime()),
        request.toleranceMinutes());
  }

  private static @Nullable LocalTime time(@Nullable String value) {
    return value == null ? null : LocalTime.parse(value);
  }
}
