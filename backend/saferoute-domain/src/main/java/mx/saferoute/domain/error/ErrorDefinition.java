package mx.saferoute.domain.error;

import java.util.Objects;

/**
 * Entrada del catálogo de errores.
 *
 * @param code identificador único y estable (p. ej. DST-002); se depreca, nunca se recicla
 * @param title título breve para el consumidor del API, en inglés
 * @param description mensaje técnico interno, en español
 * @param category clasificación semántica
 * @param severity impacto operativo, del que se deriva el nivel de log
 * @param httpStatus estado HTTP autoritativo de la respuesta
 * @param isTransient si reintentar puede resolverlo
 */
public record ErrorDefinition(
    String code,
    String title,
    String description,
    ErrorCategory category,
    Severity severity,
    int httpStatus,
    boolean isTransient) {

  public ErrorDefinition {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(description, "description");
    Objects.requireNonNull(category, "category");
    Objects.requireNonNull(severity, "severity");
    if (!code.matches("^[A-Z]{3}-\\d{3}$")) {
      throw new IllegalArgumentException("Código de error con formato inválido: " + code);
    }
  }

  /** Misma entrada con una descripción concreta del caso, conservando el código catalogado. */
  public ErrorDefinition withDescription(String detail) {
    return new ErrorDefinition(code, title, detail, category, severity, httpStatus, isTransient);
  }
}
