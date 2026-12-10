package mx.saferoute.api.controller.dto;

/**
 * Versión de configuración vigente del menor: si es mayor que la que el dispositivo aplicó, debe
 * volver a pedir sus geocercas.
 */
public record HeartbeatResponse(int configVersion) {}
