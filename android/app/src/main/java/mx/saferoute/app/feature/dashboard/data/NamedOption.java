package mx.saferoute.app.feature.dashboard.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Menor o destino elegible en un filtro, con su nombre de la caché. */
public record NamedOption(String id, String name) {

  /** Nombre de {@code id} en la lista; nulo si no está (p. ej. un menor dado de baja). */
  public static @Nullable String nameOf(List<NamedOption> options, @Nullable String id) {
    if (id == null) {
      return null;
    }
    for (NamedOption option : options) {
      if (option.id().equals(id)) {
        return option.name();
      }
    }
    return null;
  }
}
