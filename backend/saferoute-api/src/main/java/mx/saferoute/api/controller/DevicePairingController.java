package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import mx.saferoute.api.controller.dto.DevicePairingResponse;
import mx.saferoute.api.controller.dto.PairDeviceRequest;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.service.ChildService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vinculación ("inicio de sesión") del dispositivo del menor (ETS §3.2.3; RF-015, RF-016). Es
 * pública: el código de vinculación es la credencial. El límite de intentos usa la IP de origen; en
 * producción la reescribe el proxy inverso (server.forward-headers-strategy).
 */
@RestController
@Tag(name = "device", description = "Endpoints del dispositivo del menor (alcance device)")
public class DevicePairingController {

  private final ChildService childService;

  public DevicePairingController(ChildService childService) {
    this.childService = childService;
  }

  @PostMapping("/api/v1/device/pair")
  @SecurityRequirements
  @Operation(
      operationId = "pairDevice",
      summary = "Redeem a pairing code and obtain device credentials",
      description =
          "Pública: el código es la credencial (RF-015, RF-016). Errores: VAL-001, DEV-001, DEV-003, DEV-004.")
  public ResponseEntity<DevicePairingResponse> pair(
      @Valid @RequestBody PairDeviceRequest request, HttpServletRequest servletRequest) {
    PairDeviceRequest.Device device = Objects.requireNonNull(request.device());
    PairDeviceCommand command =
        new PairDeviceCommand(
            request.pairingCode(),
            device.manufacturer(),
            device.model(),
            device.osVersion(),
            device.appVersion(),
            device.pushToken(),
            Boolean.TRUE.equals(device.hasGooglePlayServices()),
            servletRequest.getRemoteAddr());
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(DevicePairingResponse.from(childService.pairDevice(command).orElseThrow()));
  }

  @PostMapping("/api/v1/device/token/refresh")
  @SecurityRequirements
  @Operation(
      operationId = "refreshDeviceTokens",
      summary = "Rotate the device refresh token and obtain a new access token",
      description =
          "Pública: el token de refresco es la credencial. Reutilizar uno ya rotado revoca la"
              + " familia (AUT-003). Errores: VAL-001, AUT-001, AUT-003.")
  public ResponseEntity<mx.saferoute.api.controller.dto.AuthResponse.Tokens> refresh(
      @Valid @RequestBody mx.saferoute.api.controller.dto.AuthRequests.Refresh request) {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(
            mx.saferoute.api.controller.dto.AuthResponse.Tokens.from(
                childService.refreshDeviceTokens(request.refreshToken()).orElseThrow()));
  }
}
