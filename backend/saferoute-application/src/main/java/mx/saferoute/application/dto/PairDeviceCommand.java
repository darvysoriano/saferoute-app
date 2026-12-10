package mx.saferoute.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * Canje de un código desde el dispositivo del menor (ETS §3.2.3).
 *
 * @param clientKey identificador del cliente para el límite de intentos (la IP de origen)
 */
public record PairDeviceCommand(
    String pairingCode,
    String manufacturer,
    String model,
    String osVersion,
    String appVersion,
    @Nullable String pushToken,
    boolean hasGooglePlayServices,
    String clientKey) {}
