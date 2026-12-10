package mx.saferoute.app.feature.dashboard.data;

import java.util.Locale;

/** Agrupación de las estadísticas (RF-055): día, semana ISO (lunes) o mes. */
public enum StatisticsPeriod {
  DAY,
  WEEK,
  MONTH;

  public String apiValue() {
    return name().toLowerCase(Locale.ROOT);
  }
}
