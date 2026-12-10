package mx.saferoute.domain.common;

/** Mecanismo que detectó el evento (columna detected_by). */
public enum DetectedBy {
  GEOFENCE_DWELL,
  GEOFENCE_EXIT,
  VERIFICATION,
  ARRIVAL_DEADLINE,
  DEVICE_REPORT,
  ON_DEMAND
}
