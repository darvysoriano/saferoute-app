package mx.saferoute.app.feature.dashboard.data;

/**
 * Conteos de eventos (RF-055). {@code arrivals} incluye las llegadas con retraso, que también se
 * cuentan aparte; {@code reEntries} son los regresos tras una salida.
 */
public record EventCounts(
    long total,
    long arrivals,
    long lateArrivals,
    long departures,
    long noArrivals,
    long reEntries,
    long deviceAlerts) {

  public static final EventCounts ZERO = new EventCounts(0, 0, 0, 0, 0, 0, 0);
}
