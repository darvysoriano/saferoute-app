package mx.saferoute.domain.rule;

/** Resultado de comparar una lectura con la geocerca de un destino (ETS §1.4.3). */
public enum GeofencePosition {
  INSIDE,
  OUTSIDE,
  AMBIGUOUS,
  INSUFFICIENT_ACCURACY
}
