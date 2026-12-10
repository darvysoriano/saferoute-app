package mx.saferoute.application.port;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.StatisticsBucket;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import org.jspecify.annotations.Nullable;

/**
 * Consultas de lectura sobre safety_event para el historial y el panel (RF-052, RF-055). Separadas
 * del repositorio del agregado: devuelven vistas, no agregados.
 */
public interface SafetyEventQueries {

  /** Posición de la página anterior en el orden pedido (paginación por llave). */
  record Position(Instant occurredAt, UUID safetyEventId) {}

  /**
   * Eventos de esos menores en [from, to), con filtros opcionales, ordenados por hora y después por
   * identificador; {@code after} continúa desde el último elemento de la página anterior.
   */
  List<HistoryItem> findHistory(
      Collection<ChildId> childIds,
      @Nullable DestinationId destinationId,
      Set<SafetyEventType> types,
      Instant from,
      Instant to,
      boolean isAscending,
      @Nullable Position after,
      int limit);

  /** Cantidad de eventos por tipo en [from, to). */
  Map<SafetyEventType, Long> countByType(Collection<ChildId> childIds, Instant from, Instant to);

  /**
   * Conteos por tipo agrupados en periodos que empiezan en la zona dada: día, semana ISO (lunes) o
   * mes, solo con los eventos en [from, to).
   */
  List<StatisticsBucket> countByPeriod(
      Collection<ChildId> childIds,
      @Nullable DestinationId destinationId,
      StatisticsBucket.Period period,
      ZoneId zone,
      Instant from,
      Instant to);
}
