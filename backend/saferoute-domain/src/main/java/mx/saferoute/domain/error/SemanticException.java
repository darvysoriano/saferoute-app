package mx.saferoute.domain.error;

import org.jspecify.annotations.Nullable;

/**
 * Única excepción del sistema para flujos inesperados (SDD §4.9). La semántica viaja en su {@link
 * ErrorDefinition}, no en el tipo: no se crean jerarquías de excepciones por capa.
 */
public final class SemanticException extends RuntimeException {

  private final ErrorDefinition error;

  public SemanticException(ErrorDefinition error) {
    this(error, null);
  }

  public SemanticException(ErrorDefinition error, @Nullable Throwable cause) {
    super(error.code() + ": " + error.description(), cause);
    this.error = error;
  }

  public ErrorDefinition error() {
    return error;
  }
}
