package mx.saferoute.app.feature.dashboard.ui;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import mx.saferoute.app.feature.dashboard.data.Statistics;
import mx.saferoute.app.feature.dashboard.data.StatisticsPeriod;

/** Textos y proporciones de las estadísticas, independientes de Android. */
public final class DashboardFormatter {

  private DashboardFormatter() {}

  /** Día: «lun 9 nov»; semana: fecha del lunes, «9 nov»; mes: «noviembre 2026». */
  public static String bucketLabel(
      Statistics.Bucket bucket, StatisticsPeriod period, Locale locale) {
    String pattern =
        switch (period) {
          case DAY -> "EEE d MMM";
          case WEEK -> "d MMM";
          case MONTH -> "LLLL yyyy";
        };
    return DateTimeFormatter.ofPattern(pattern, locale).format(bucket.periodStart());
  }

  /** Ancho de la barra de un periodo (0 a 100) respecto al periodo con más eventos. */
  public static int barPercent(long total, long maxTotal) {
    if (maxTotal <= 0 || total <= 0) {
      return 0;
    }
    return (int) Math.max(1, Math.min(100, Math.round(total * 100.0 / maxTotal)));
  }

  /** Minutos completos desde la última actualización, para la copia en caché. */
  public static long minutesSince(java.time.Instant fetchedAt, java.time.Instant now) {
    return Math.max(0, java.time.Duration.between(fetchedAt, now).toMinutes());
  }
}
