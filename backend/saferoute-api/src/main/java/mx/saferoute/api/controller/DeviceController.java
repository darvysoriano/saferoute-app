package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import mx.saferoute.api.controller.dto.DeviceEventsRequest;
import mx.saferoute.api.controller.dto.DeviceEventsResponse;
import mx.saferoute.api.controller.dto.DeviceGeofencesResponse;
import mx.saferoute.api.controller.dto.DeviceLocationRequest;
import mx.saferoute.api.controller.dto.HeartbeatRequest;
import mx.saferoute.api.controller.dto.HeartbeatResponse;
import mx.saferoute.api.security.CurrentDevice;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.dto.DeviceLocationCommand;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.application.service.DeviceService;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.VerificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints del dispositivo del menor (SDD §7.8), con token de alcance device. Un dispositivo
 * desvinculado recibe 401 con DEV-002.
 */
@RestController
@RequestMapping("/api/v1/device")
@Tag(name = "device", description = "Endpoints del dispositivo del menor (alcance device)")
public class DeviceController {

  private final DestinationService destinationService;
  private final DeviceService deviceService;
  private final SafetyEventService safetyEventService;
  private final VerificationService verificationService;

  public DeviceController(
      DestinationService destinationService,
      DeviceService deviceService,
      SafetyEventService safetyEventService,
      VerificationService verificationService) {
    this.destinationService = destinationService;
    this.deviceService = deviceService;
    this.safetyEventService = safetyEventService;
    this.verificationService = verificationService;
  }

  @org.springframework.web.bind.annotation.PutMapping("/push-token/{token}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "updateDevicePushToken",
      summary = "Register the child's phone FCM token",
      description = "Necesario para LOCATION_REQUEST (RF-044). Errores: NTF-001, DEV-002.")
  public void pushToken(
      @AuthenticationPrincipal Jwt jwt,
      @org.springframework.web.bind.annotation.PathVariable String token) {
    deviceService.updatePushToken(CurrentDevice.of(jwt), token).orElseThrow();
  }

  @PostMapping("/locations")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @Operation(
      operationId = "sendDeviceLocation",
      summary = "Report a location reading, usually in reply to a LOCATION_REQUEST push",
      description =
          "Responde a la verificación cada 20 minutos (RF-044) o a la confirmación de salida:"
              + " la lectura se evalúa en cada sesión abierta del menor. Una respuesta tardía se"
              + " guarda para el historial. Errores: VAL-001, DEV-002.")
  public void location(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeviceLocationRequest request) {
    verificationService
        .recordDeviceLocation(
            CurrentDevice.of(jwt),
            new DeviceLocationCommand(
                request.locationRequestId(),
                request.latitude(),
                request.longitude(),
                request.accuracyMeters(),
                request.capturedAt(),
                Boolean.TRUE.equals(request.isMock())))
        .orElseThrow();
  }

  @GetMapping("/geofences")
  @Operation(
      operationId = "getDeviceGeofences",
      summary = "Get the child's active geofences and configuration version",
      description =
          "Destinos vigilables asignados al menor (RF-027). Errores: DEV-002 (dispositivo"
              + " desvinculado).")
  public DeviceGeofencesResponse geofences(@AuthenticationPrincipal Jwt jwt) {
    return DeviceGeofencesResponse.from(
        destinationService.deviceGeofences(CurrentDevice.of(jwt)).orElseThrow());
  }

  @PostMapping("/events")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @Operation(
      operationId = "sendDeviceEvents",
      summary = "Report a batch of geofence and device events",
      description =
          "Hasta 100 eventos. Responde 202 con accepted, duplicates (eventId ya recibido, RF-037)"
              + " y rejected (con su código, sin reintento). GEOFENCE_DWELL registra la llegada"
              + " (RF-030) o el reingreso (RF-033); GEOFENCE_EXIT, la salida (RF-032). Errores:"
              + " VAL-001 (estructura del lote), DEV-002 (dispositivo desvinculado).")
  public DeviceEventsResponse events(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeviceEventsRequest request) {
    List<DeviceEventCommand> commands =
        Objects.requireNonNull(request.events()).stream().map(DeviceController::command).toList();
    return DeviceEventsResponse.from(
        safetyEventService.registerDeviceEvents(CurrentDevice.of(jwt), commands).orElseThrow());
  }

  @PostMapping("/heartbeat")
  @Operation(
      operationId = "sendHeartbeat",
      summary = "Report permissions, battery and the applied configuration version",
      description =
          "Confirma la versión de geocercas aplicada (RF-027) y devuelve la vigente. Errores:"
              + " VAL-001, DEV-002.")
  public HeartbeatResponse heartbeat(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody HeartbeatRequest request) {
    int current =
        deviceService
            .reportStatus(
                CurrentDevice.of(jwt),
                new DeviceStatusCommand(
                    request.locationPermission(),
                    Boolean.TRUE.equals(request.isPreciseLocation()),
                    Boolean.TRUE.equals(request.isBatteryOptimizationExempt()),
                    request.batteryLevel(),
                    Objects.requireNonNull(request.appliedConfigVersion())))
            .orElseThrow();
    return new HeartbeatResponse(current);
  }

  private static DeviceEventCommand command(DeviceEventsRequest.Event event) {
    DeviceEventsRequest.Location location = event.location();
    return new DeviceEventCommand(
        Objects.requireNonNull(event.eventId()),
        event.type(),
        event.destinationId(),
        event.occurredAt(),
        location == null ? null : location.latitude(),
        location == null ? null : location.longitude(),
        location == null ? null : location.accuracyMeters(),
        location != null && Boolean.TRUE.equals(location.isMock()));
  }
}
