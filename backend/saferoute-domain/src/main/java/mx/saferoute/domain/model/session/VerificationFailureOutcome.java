package mx.saferoute.domain.model.session;

/** Qué hacer tras un ciclo de verificación sin respuesta del dispositivo (SDD §9.3). */
public enum VerificationFailureOutcome {
  /** Reintentar a los 10 minutos: aún no se cumplen 30 minutos sin contacto. */
  RETRY_LATER,
  /** Se emitió la alerta de dispositivo sin conexión (RF-041). */
  OFFLINE_ALERTED,
  /** La alerta ya se emitió en esta sesión; solo se continúa con el ciclo siguiente. */
  ALREADY_ALERTED
}
