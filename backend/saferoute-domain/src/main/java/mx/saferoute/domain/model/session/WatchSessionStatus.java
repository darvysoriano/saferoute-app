package mx.saferoute.domain.model.session;

/** Estados de la sesión de vigilancia (SDD §4.5). */
public enum WatchSessionStatus {
  /** Sesión creada, ventana sin abrir. */
  SCHEDULED,
  /** Ventana abierta, sin llegada. */
  AWAITING,
  /** Se emitió la alerta de no llegada. */
  OVERDUE,
  /** El menor está en el destino. */
  PRESENT,
  /** El menor salió tras haber llegado. */
  AWAY,
  /** Ventana terminada. */
  CLOSED,
  /** Destino pausado, editado o eliminado. */
  CANCELLED;

  /** La ventana está abierta y la sesión se vigila (verificación cada 20 minutos). */
  public boolean isOpen() {
    return this == AWAITING || this == OVERDUE || this == PRESENT || this == AWAY;
  }

  public boolean isFinished() {
    return this == CLOSED || this == CANCELLED;
  }
}
