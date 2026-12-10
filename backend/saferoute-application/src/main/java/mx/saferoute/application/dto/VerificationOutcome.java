package mx.saferoute.application.dto;

/** Resultado de una tarea del ciclo de verificación (métrica saferoute.verification.outcome). */
public enum VerificationOutcome {
  /** Tarea obsoleta: la sesión terminó o el ciclo ya avanzó. */
  OBSOLETE,
  /** Se usó una lectura reciente sin despertar al dispositivo. */
  REUSED_READING,
  /** Se pidió una lectura al dispositivo por FCM. */
  LOCATION_REQUESTED,
  /** Sin dispositivo con token: el ciclo cuenta como fallido. */
  NO_DEVICE,
  /** El dispositivo no respondió a tiempo; se reintenta a los 10 minutos. */
  RETRY_LATER,
  /** El dispositivo no respondió y lleva más de 30 minutos sin contacto (RF-041). */
  OFFLINE_ALERTED,
  /** La solicitud ya se había respondido. */
  ANSWERED
}
