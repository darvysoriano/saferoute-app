package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Canje del código desde el dispositivo del menor (ETS §3.2.3). */
public record PairDeviceRequest(
    @NotBlank(message = "El código es obligatorio") String pairingCode,
    @NotNull(message = "Faltan los datos del dispositivo") @Valid @Nullable Device device) {

  @Schema(name = "PairingDeviceInfo")
  public record Device(
      @NotBlank(message = "Obligatorio") @Size(max = 50, message = "Hasta 50 caracteres")
          String manufacturer,
      @NotBlank(message = "Obligatorio") @Size(max = 50, message = "Hasta 50 caracteres")
          String model,
      @NotBlank(message = "Obligatorio") @Size(max = 50, message = "Hasta 50 caracteres")
          String osVersion,
      @NotBlank(message = "Obligatorio") @Size(max = 50, message = "Hasta 50 caracteres")
          String appVersion,
      @Size(max = 500, message = "Hasta 500 caracteres") @Nullable String pushToken,
      @NotNull(message = "Obligatorio") @Nullable Boolean hasGooglePlayServices) {}
}
