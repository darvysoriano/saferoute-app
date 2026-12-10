package mx.saferoute.api.error;

import java.net.URI;
import java.util.List;
import mx.saferoute.domain.error.ErrorCategory;
import mx.saferoute.domain.error.ErrorDefinition;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/** Construye las respuestas application/problem+json del catálogo de errores (ETS §3.1). */
final class ProblemDetails {

  /** Base del campo type; el dominio definitivo está pendiente (PT-06). */
  static final String TYPE_BASE = "https://api.saferoute.example/errors/";

  private ProblemDetails() {}

  /**
   * El detalle solo se expone en errores de validación: en el resto la descripción del catálogo es
   * un mensaje técnico interno.
   */
  static ProblemDetail of(ErrorDefinition error, String correlationId) {
    ProblemDetail problem = ProblemDetail.forStatus(HttpStatusCode.valueOf(error.httpStatus()));
    problem.setType(URI.create(TYPE_BASE + error.code()));
    problem.setTitle(error.title());
    if (error.category() == ErrorCategory.VALIDATION) {
      problem.setDetail(error.description());
    }
    problem.setProperty("code", error.code());
    problem.setProperty("correlationId", correlationId);
    return problem;
  }

  static ProblemDetail withFieldErrors(
      ErrorDefinition error, String correlationId, List<FieldError> errors) {
    ProblemDetail problem = of(error, correlationId);
    problem.setProperty("errors", errors);
    return problem;
  }

  /** Campo inválido de la petición. */
  record FieldError(String field, String message) {}
}
