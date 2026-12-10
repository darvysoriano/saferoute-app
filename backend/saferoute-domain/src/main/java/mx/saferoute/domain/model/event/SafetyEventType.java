package mx.saferoute.domain.model.event;

/**
 * Tipos de evento (catálogo cat_event_type, R__cat_event_type.sql). Esta enumeración es la fuente
 * en código; el catálogo de la base la replica para las consultas y las métricas.
 */
public enum SafetyEventType {
  ARRIVAL(false, true),
  LATE_ARRIVAL(false, true),
  DEPARTURE(true, true),
  RETURN(false, true),
  NO_ARRIVAL(true, true),
  PERMISSION_REVOKED(true, true),
  DEVICE_OFFLINE(false, true),
  DEVICE_RECONNECTED(false, true),
  BATTERY_LOW(false, true),
  /** Solo aparece en la bandeja de los demás tutores; no genera push (SDD §10.2). */
  LOCATION_QUERY(false, false);

  private final boolean isPriorityByDefault;
  private final boolean isPushed;

  SafetyEventType(boolean isPriorityByDefault, boolean isPushed) {
    this.isPriorityByDefault = isPriorityByDefault;
    this.isPushed = isPushed;
  }

  /** Alerta prioritaria salvo que el tutor indique lo contrario (RF-054). */
  public boolean isPriorityByDefault() {
    return isPriorityByDefault;
  }

  /** Genera notificación push además de la entrada en la bandeja. */
  public boolean isPushed() {
    return isPushed;
  }
}
