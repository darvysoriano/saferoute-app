package mx.saferoute.domain.common;

import java.util.Objects;
import java.util.function.Function;
import mx.saferoute.domain.error.ErrorDefinition;
import mx.saferoute.domain.error.SemanticException;
import org.jspecify.annotations.Nullable;

/**
 * Resultado de una operación con flujo esperado (SDD §4.9). El dominio falla con exactamente un
 * error del catálogo; la lista de errores de validación pertenece a la capa de aplicación.
 *
 * @param <T> tipo del valor en caso de éxito
 */
public sealed interface Result<T> permits Result.Success, Result.Failure {

  /** Éxito con su valor (nulo cuando la operación no produce valor). */
  record Success<T>(@Nullable T value) implements Result<T> {}

  /** Fallo con el error del catálogo que lo explica. */
  record Failure<T>(ErrorDefinition error) implements Result<T> {
    public Failure {
      Objects.requireNonNull(error, "error");
    }
  }

  static <T> Result<T> success(T value) {
    return new Success<>(Objects.requireNonNull(value, "value"));
  }

  static Result<Void> ok() {
    return new Success<>(null);
  }

  static <T> Result<T> failure(ErrorDefinition error) {
    return new Failure<>(error);
  }

  default boolean isSuccess() {
    return this instanceof Success<T>;
  }

  default boolean isFailure() {
    return this instanceof Failure<T>;
  }

  /** Error del fallo; solo debe llamarse cuando {@link #isFailure()} es verdadero. */
  default ErrorDefinition error() {
    return switch (this) {
      case Failure<T> failure -> failure.error();
      case Success<T> success -> throw new IllegalStateException("El resultado es un éxito");
    };
  }

  /** Valor del éxito; un fallo se convierte en {@link SemanticException} con su error. */
  default @Nullable T orElseThrow() {
    return switch (this) {
      case Success<T> success -> success.value();
      case Failure<T> failure -> throw new SemanticException(failure.error());
    };
  }

  default <U> Result<U> map(Function<? super T, ? extends U> mapper) {
    return switch (this) {
      case Success<T> success -> Result.success(mapper.apply(success.value()));
      case Failure<T> failure -> Result.failure(failure.error());
    };
  }

  default <U> Result<U> flatMap(Function<? super T, Result<U>> mapper) {
    return switch (this) {
      case Success<T> success -> mapper.apply(success.value());
      case Failure<T> failure -> Result.failure(failure.error());
    };
  }
}
