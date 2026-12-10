package mx.saferoute.app.core.data;

import org.jspecify.annotations.Nullable;

/**
 * Resultado de una operación remota sin caché: el valor o el error con el código del catálogo
 * (p. ej. {@code AUT-004}) que la UI convierte en un mensaje.
 */
public record Outcome<T>(@Nullable T value, @Nullable LoadError error, @Nullable String problemCode) {

  public static <T> Outcome<T> success(T value) {
    return new Outcome<>(value, null, null);
  }

  public static <T> Outcome<T> failure(LoadError error, @Nullable String problemCode) {
    return new Outcome<>(null, error, problemCode);
  }

  public boolean isSuccess() {
    return error == null;
  }
}
