package mx.saferoute.domain.rule;

/** Qué hacer con una lectura de ubicación según el estado de la sesión (SDD §9.3). */
public enum PositionDecision {
  /** Registrar la llegada (llegada perdida por la geocerca o confirmada por lectura fresca). */
  REGISTER_ARRIVAL,
  /** Registrar el reingreso tras una salida. */
  REGISTER_RETURN,
  /** Primera lectura fuera: fijar la salida sospechada y confirmar en 3 minutos. */
  SUSPECT_DEPARTURE,
  /** La salida sospechada se confirma. */
  CONFIRM_DEPARTURE,
  /** El menor sigue en el destino: limpiar la salida sospechada, si la había. */
  CONFIRMED_INSIDE,
  /** La precisión no permite decidir: pedir otra lectura. */
  REQUEST_FRESH_LOCATION,
  /** Ningún cambio de estado. */
  NO_CHANGE
}
