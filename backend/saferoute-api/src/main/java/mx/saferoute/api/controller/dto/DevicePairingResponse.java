package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import mx.saferoute.application.dto.DeviceCredentials;

/**
 * Credenciales del dispositivo vinculado (ETS §3.2.3). El token de refresco del dispositivo no
 * vence mientras siga vinculado, por eso no lleva fecha de vencimiento.
 */
public record DevicePairingResponse(
    UUID deviceId, Child child, Tokens tokens, int geofenceConfigVersion) {

  @Schema(name = "DevicePairingChild")
  public record Child(UUID childId, String displayName) {}

  @Schema(name = "DeviceTokens")
  public record Tokens(
      String tokenType, String accessToken, Instant accessTokenExpiresAt, String refreshToken) {}

  public static DevicePairingResponse from(DeviceCredentials credentials) {
    return new DevicePairingResponse(
        credentials.deviceId().value(),
        new Child(credentials.childId().value(), credentials.childDisplayName().value()),
        new Tokens(
            "Bearer",
            credentials.accessToken().value(),
            credentials.accessToken().expiresAt(),
            credentials.refreshToken()),
        credentials.geofenceConfigVersion());
  }
}
