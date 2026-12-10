package mx.saferoute.api.controller.dto;

import java.util.Map;
import mx.saferoute.domain.model.event.SafetyEventType;

/**
 * Conteos de eventos por categoría (RF-055). {@code arrivals} incluye las llegadas tardías, que
 * además se cuentan aparte; {@code reEntries} son los regresos tras una salida.
 */
public record EventCounts(
    long total,
    long arrivals,
    long lateArrivals,
    long departures,
    long noArrivals,
    long reEntries,
    long deviceAlerts) {

  public static EventCounts from(Map<SafetyEventType, Long> counts) {
    long late = counts.getOrDefault(SafetyEventType.LATE_ARRIVAL, 0L);
    return new EventCounts(
        counts.values().stream().mapToLong(Long::longValue).sum(),
        counts.getOrDefault(SafetyEventType.ARRIVAL, 0L) + late,
        late,
        counts.getOrDefault(SafetyEventType.DEPARTURE, 0L),
        counts.getOrDefault(SafetyEventType.NO_ARRIVAL, 0L),
        counts.getOrDefault(SafetyEventType.RETURN, 0L),
        counts.getOrDefault(SafetyEventType.PERMISSION_REVOKED, 0L)
            + counts.getOrDefault(SafetyEventType.DEVICE_OFFLINE, 0L)
            + counts.getOrDefault(SafetyEventType.BATTERY_LOW, 0L));
  }
}
