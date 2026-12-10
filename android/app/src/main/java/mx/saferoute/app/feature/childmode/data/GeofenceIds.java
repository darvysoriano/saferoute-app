package mx.saferoute.app.feature.childmode.data;

import org.jspecify.annotations.Nullable;

/** Identificadores de geocerca {@code dst:{destinationId}:in|out} (SDD §5.5). */
public final class GeofenceIds {

  static final String PREFIX = "dst:";
  static final String INSIDE = ":in";
  static final String OUTSIDE = ":out";

  private GeofenceIds() {}

  public static String inside(String destinationId) {
    return PREFIX + destinationId + INSIDE;
  }

  public static String outside(String destinationId) {
    return PREFIX + destinationId + OUTSIDE;
  }

  /** Destino de un identificador propio, o nulo si no lo es. */
  public static @Nullable String destinationOf(String requestId) {
    if (!requestId.startsWith(PREFIX)) {
      return null;
    }
    String rest = requestId.substring(PREFIX.length());
    if (rest.endsWith(INSIDE)) {
      return rest.substring(0, rest.length() - INSIDE.length());
    }
    if (rest.endsWith(OUTSIDE)) {
      return rest.substring(0, rest.length() - OUTSIDE.length());
    }
    return null;
  }
}
