package mx.saferoute.application.dto;

import java.time.LocalDate;
import java.util.Map;
import mx.saferoute.domain.model.event.SafetyEventType;

/**
 * Conteo de eventos de un periodo (RF-055). {@code periodStart} es la fecha local del inicio: el
 * día, el lunes de la semana ISO o el primer día del mes.
 */
public record StatisticsBucket(LocalDate periodStart, Map<SafetyEventType, Long> counts) {

  public StatisticsBucket {
    counts = Map.copyOf(counts);
  }

  public enum Period {
    DAY,
    WEEK,
    MONTH
  }

  public long count(SafetyEventType type) {
    return counts.getOrDefault(type, 0L);
  }

  public long total() {
    return counts.values().stream().mapToLong(Long::longValue).sum();
  }
}
