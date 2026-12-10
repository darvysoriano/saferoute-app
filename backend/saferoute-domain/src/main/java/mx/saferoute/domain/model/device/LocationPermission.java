package mx.saferoute.domain.model.device;

/** Permiso de ubicación concedido en el dispositivo del menor. */
public enum LocationPermission {
  /** "Permitir todo el tiempo": necesario para geocercas en segundo plano. */
  ALWAYS,
  WHILE_IN_USE,
  DENIED
}
