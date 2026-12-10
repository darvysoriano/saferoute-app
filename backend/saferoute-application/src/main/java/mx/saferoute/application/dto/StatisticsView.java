package mx.saferoute.application.dto;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * Estadísticas del grupo por periodo (RF-055), calculadas solo con los eventos vigentes.
 *
 * @param availableFrom inicio de la retención de 30 días: los periodos que empiezan antes están
 *     incompletos
 */
public record StatisticsView(
    StatisticsBucket.Period period,
    ZoneId timeZone,
    Instant availableFrom,
    List<StatisticsBucket> buckets) {

  public StatisticsView {
    buckets = List.copyOf(buckets);
  }
}
