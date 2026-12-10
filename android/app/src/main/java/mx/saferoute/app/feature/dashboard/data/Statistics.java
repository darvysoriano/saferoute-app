package mx.saferoute.app.feature.dashboard.data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Estadísticas de los últimos 30 días (RF-055). El primer periodo puede estar incompleto: empieza
 * antes de {@code availableFrom}.
 */
public record Statistics(
    StatisticsPeriod period, ZoneId timeZone, Instant availableFrom, List<Bucket> buckets) {

  public record Bucket(LocalDate periodStart, EventCounts counts) {}

  /** El periodo empieza antes de la retención: sus conteos son parciales. */
  public boolean isPartial(Bucket bucket) {
    return bucket.periodStart().atStartOfDay(timeZone).toInstant().isBefore(availableFrom);
  }

  /** Mayor total de un periodo, para escalar las barras. */
  public long maxTotal() {
    return buckets.stream().mapToLong(bucket -> bucket.counts().total()).max().orElse(0);
  }

  public EventCounts sum() {
    long total = 0, arrivals = 0, late = 0, departures = 0, noArrivals = 0, reEntries = 0;
    long deviceAlerts = 0;
    for (Bucket bucket : buckets) {
      EventCounts counts = bucket.counts();
      total += counts.total();
      arrivals += counts.arrivals();
      late += counts.lateArrivals();
      departures += counts.departures();
      noArrivals += counts.noArrivals();
      reEntries += counts.reEntries();
      deviceAlerts += counts.deviceAlerts();
    }
    return new EventCounts(total, arrivals, late, departures, noArrivals, reEntries, deviceAlerts);
  }
}
