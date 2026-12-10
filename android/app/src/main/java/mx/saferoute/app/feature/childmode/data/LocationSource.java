package mx.saferoute.app.feature.childmode.data;

import org.jspecify.annotations.Nullable;

/**
 * Fuente de ubicación del modo menor; la implementa FusedLocationSource. Bloqueante: se llama
 * desde un worker.
 */
public interface LocationSource {

  /** Lectura de alta precisión o reciente; nula si no se obtuvo a tiempo o falta el permiso. */
  @Nullable LocationReading current();
}
