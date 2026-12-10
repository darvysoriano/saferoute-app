package mx.saferoute.app.core.data;

import org.jspecify.annotations.Nullable;

/**
 * Resultado de una carga con caché: el valor del servidor, el de la caché con el error que impidió
 * actualizarlo, o solo el error si no hay caché.
 */
public record Loaded<T>(@Nullable T value, boolean isFromCache, @Nullable LoadError error) {

  public static <T> Loaded<T> fresh(T value) {
    return new Loaded<>(value, false, null);
  }

  public static <T> Loaded<T> cached(T value, LoadError error) {
    return new Loaded<>(value, true, error);
  }

  public static <T> Loaded<T> failed(LoadError error) {
    return new Loaded<>(null, false, error);
  }
}
