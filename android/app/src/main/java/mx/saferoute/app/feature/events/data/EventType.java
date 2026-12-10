package mx.saferoute.app.feature.events.data;

import java.util.EnumSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** Tipos de evento del historial (catálogo cat_event_type). */
public enum EventType {
  ARRIVAL,
  LATE_ARRIVAL,
  DEPARTURE,
  RETURN,
  NO_ARRIVAL,
  PERMISSION_REVOKED,
  DEVICE_OFFLINE,
  DEVICE_RECONNECTED,
  BATTERY_LOW,
  LOCATION_QUERY,
  /** Tipo nuevo del servidor que esta versión de la app no conoce. */
  UNKNOWN;

  public static EventType from(@Nullable String value) {
    if (value == null) {
      return UNKNOWN;
    }
    try {
      return valueOf(value);
    } catch (IllegalArgumentException e) {
      return UNKNOWN;
    }
  }

  /** Grupos de los chips de filtro: cada uno equivale a uno o más tipos. */
  public enum Category {
    ARRIVALS(EnumSet.of(ARRIVAL, LATE_ARRIVAL)),
    DEPARTURES(EnumSet.of(DEPARTURE)),
    NO_ARRIVALS(EnumSet.of(NO_ARRIVAL)),
    RE_ENTRIES(EnumSet.of(RETURN)),
    DEVICE(EnumSet.of(PERMISSION_REVOKED, DEVICE_OFFLINE, DEVICE_RECONNECTED, BATTERY_LOW)),
    LOCATION_QUERIES(EnumSet.of(LOCATION_QUERY));

    private final Set<EventType> types;

    Category(Set<EventType> types) {
      this.types = types;
    }

    public Set<EventType> types() {
      return EnumSet.copyOf(types);
    }
  }
}
