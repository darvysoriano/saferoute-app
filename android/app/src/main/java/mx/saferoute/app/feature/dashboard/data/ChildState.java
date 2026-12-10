package mx.saferoute.app.feature.dashboard.data;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Estado de un menor en el panel, en orden de gravedad descendente. */
public enum ChildState {
  OFFLINE,
  OVERDUE,
  AWAY,
  ON_THE_WAY,
  AT_DESTINATION,
  NO_WINDOW,
  /** Valor nuevo del servidor que esta versión de la app no conoce. */
  UNKNOWN;

  public static ChildState from(@Nullable String value) {
    if (value == null) {
      return UNKNOWN;
    }
    try {
      return valueOf(value.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      return UNKNOWN;
    }
  }

  public String apiValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  /** Requiere atención del tutor: se muestra con el color de alerta. */
  public boolean isAlert() {
    return this == OFFLINE || this == OVERDUE || this == AWAY;
  }
}
