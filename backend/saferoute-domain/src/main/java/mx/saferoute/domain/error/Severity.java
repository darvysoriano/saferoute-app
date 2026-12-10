package mx.saferoute.domain.error;

/** Impacto operativo de un error. Determina el nivel de log (SDD §4.9). */
public enum Severity {
  /** Flujo controlado: validación, recurso no encontrado. Nivel WARN. */
  LOW,
  /** Regla de negocio violada. Nivel WARN. */
  MEDIUM,
  /** Integración externa caída o degradación del servicio. Nivel ERROR. */
  HIGH,
  /** Base de datos caída o posible pérdida de datos. Nivel ERROR. */
  CRITICAL
}
