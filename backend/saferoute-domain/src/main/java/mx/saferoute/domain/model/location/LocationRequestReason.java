package mx.saferoute.domain.model.location;

/** Motivo de la solicitud; determina el plazo de respuesta. */
public enum LocationRequestReason {
  /** Consulta del tutor (RF-050): 30 s. */
  ON_DEMAND,
  /** Ciclo de verificación cada 20 minutos (RF-044): 5 min. */
  VERIFICATION,
  /** Comprobación antes de alertar la no llegada (RF-035): 2 min. */
  ARRIVAL_DEADLINE,
  /** Confirmación de una llegada con lectura dudosa (SDD §8.3): 2 min. */
  ARRIVAL_CONFIRMATION
}
