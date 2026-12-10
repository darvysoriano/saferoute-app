package mx.saferoute.application.port;

/** Resultado del procesamiento de un evento del dispositivo (device_event.processing_status). */
public enum DeviceEventOutcome {
  /** Pendiente de un procesador que todavía no existe (permisos, batería). */
  PENDING,
  /** Aplicado a la sesión o sin efecto por ya estar aplicado (llegada repetida). */
  PROCESSED,
  /** Solo historial: sin sesión, fuera de ventana, lectura no concluyente o destino no asignado. */
  IGNORED
}
