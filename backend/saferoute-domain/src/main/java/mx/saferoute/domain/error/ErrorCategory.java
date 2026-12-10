package mx.saferoute.domain.error;

/** Qué pasó, no desde qué capa pasó. Determina el estado HTTP y la política de reintento. */
public enum ErrorCategory {
  VALIDATION,
  BUSINESS,
  RESOURCE,
  SECURITY,
  INTEGRATION,
  INFRASTRUCTURE,
  UNEXPECTED
}
