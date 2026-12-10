package mx.saferoute.api.error;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.error.ErrorDefinition;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.error.SemanticException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce toda falla a application/problem+json con {@code code} y {@code correlationId} (SDD §4.9,
 * ETS §3.1). Los logs llevan solo el código y el identificador de correlación, nunca datos
 * personales ni tokens (RNF-SEG-08).
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(SemanticException.class)
  ResponseEntity<ProblemDetail> handleSemantic(SemanticException ex, HttpServletRequest request) {
    ErrorDefinition error = ex.error();
    LOG.debug("Petición rechazada con {}", error.code());
    return respond(ProblemDetails.of(error, CorrelationIdFilter.of(request)));
  }

  /**
   * Sin token, token inválido o vencido, o token de otro tipo de principal (un dispositivo en una
   * ruta de tutor): siempre 401 con AUT-001. Llega aquí desde la cadena de seguridad.
   */
  @ExceptionHandler({AuthenticationException.class, AccessDeniedException.class})
  ResponseEntity<ProblemDetail> handleSecurity(Exception ex, HttpServletRequest request) {
    ProblemDetail problem =
        ProblemDetails.of(Errors.Auth.INVALID_CREDENTIALS, CorrelationIdFilter.of(request));
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
    String correlationId = CorrelationIdFilter.of(request);
    LOG.error("Error no clasificado (correlationId={})", correlationId, ex);
    return respond(ProblemDetails.of(Errors.Unexpected.UNCLASSIFIED, correlationId));
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<ProblemDetails.FieldError> errors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(error ->
                new ProblemDetails.FieldError(
                    error.getField(),
                    error.getDefaultMessage() == null
                        ? "Valor inválido"
                        : error.getDefaultMessage()))
            .toList();
    ProblemDetail problem =
        ProblemDetails.withFieldErrors(
            Errors.Validation.INVALID_INPUT, correlationId(request), errors);
    return ResponseEntity.badRequest()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  /**
   * Errores propios de Spring MVC (JSON mal formado, tipo de parámetro inválido, ruta o método
   * inexistentes): se conserva su estado y se agregan los campos del contrato.
   */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex,
      @Nullable Object body,
      HttpHeaders headers,
      HttpStatusCode statusCode,
      WebRequest request) {
    ErrorDefinition error =
        statusCode.is5xxServerError()
            ? Errors.Unexpected.UNCLASSIFIED
            : Errors.Validation.INVALID_INPUT;
    ProblemDetail problem = ProblemDetails.of(error, correlationId(request));
    problem.setStatus(statusCode.value());
    return ResponseEntity.status(statusCode)
        .headers(headers)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  private static ResponseEntity<ProblemDetail> respond(ProblemDetail problem) {
    return ResponseEntity.status(problem.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  private static String correlationId(WebRequest request) {
    HttpServletRequest servletRequest =
        request instanceof NativeWebRequest nativeRequest
            ? nativeRequest.getNativeRequest(HttpServletRequest.class)
            : null;
    return servletRequest == null
        ? UuidV7.next().toString()
        : CorrelationIdFilter.of(servletRequest);
  }
}
