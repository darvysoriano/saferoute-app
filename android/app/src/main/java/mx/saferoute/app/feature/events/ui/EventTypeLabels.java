package mx.saferoute.app.feature.events.ui;

import androidx.annotation.StringRes;
import mx.saferoute.app.R;
import mx.saferoute.app.feature.events.data.EventType;

/** Texto de cada tipo de evento; lo comparten el historial y la bandeja de Eventos. */
public final class EventTypeLabels {

  private EventTypeLabels() {}

  @StringRes
  public static int of(EventType type) {
    return switch (type) {
      case ARRIVAL -> R.string.event_arrival;
      case LATE_ARRIVAL -> R.string.event_late_arrival;
      case DEPARTURE -> R.string.event_departure;
      case RETURN -> R.string.event_return;
      case NO_ARRIVAL -> R.string.event_no_arrival;
      case PERMISSION_REVOKED -> R.string.event_permission_revoked;
      case DEVICE_OFFLINE -> R.string.event_device_offline;
      case DEVICE_RECONNECTED -> R.string.event_device_reconnected;
      case BATTERY_LOW -> R.string.event_battery_low;
      case LOCATION_QUERY -> R.string.event_location_query;
      case UNKNOWN -> R.string.event_unknown;
    };
  }
}
