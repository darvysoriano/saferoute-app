package mx.saferoute.api.controller.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import mx.saferoute.application.dto.StatisticsView;

/**
 * Estadísticas por día, semana ISO (lunes) o mes (RF-055), solo con los eventos de los últimos 30
 * días: los periodos que empiezan antes de {@code availableFrom} están incompletos.
 */
public record StatisticsResponse(
    String period, String timeZone, Instant availableFrom, List<Bucket> buckets) {

  public record Bucket(LocalDate periodStart, EventCounts counts) {}

  public static StatisticsResponse from(StatisticsView view) {
    return new StatisticsResponse(
        view.period().name().toLowerCase(Locale.ROOT),
        view.timeZone().getId(),
        view.availableFrom(),
        view.buckets().stream()
            .map(bucket -> new Bucket(bucket.periodStart(), EventCounts.from(bucket.counts())))
            .toList());
  }
}
