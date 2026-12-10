package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.StatisticsBucket;
import mx.saferoute.application.port.SafetyEventQueries;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Consultas del historial y del panel sobre safety_event. Usan el índice
 * ix_safety_event_child_id_occurred_at (child_id, occurred_at DESC) INCLUDE (event_type_id,
 * destination_id): el filtro por menor y rango de fechas y el orden por hora se resuelven en el
 * índice. La paginación es por llave (occurred_at, safety_event_id), sin OFFSET: el costo de una
 * página no crece con su número y no se repiten eventos al llegar otros nuevos. Las condiciones
 * opcionales se agregan al SQL solo cuando hay filtro; ningún valor del usuario se concatena.
 */
public final class JpaSafetyEventQueries implements SafetyEventQueries {

  private static final String FROM_EVENTS =
      " FROM safety_event e JOIN cat_event_type t ON t.event_type_id = e.event_type_id"
          + " WHERE e.child_id IN (:childIds) AND e.occurred_at >= :from AND e.occurred_at < :to";

  private final EntityManager entityManager;

  public JpaSafetyEventQueries(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public List<HistoryItem> findHistory(
      Collection<ChildId> childIds,
      @Nullable DestinationId destinationId,
      Set<SafetyEventType> types,
      Instant from,
      Instant to,
      boolean isAscending,
      @Nullable Position after,
      int limit) {
    StringBuilder sql =
        new StringBuilder(
            "SELECT e.safety_event_id, t.code, e.child_id, e.destination_id, e.occurred_at,"
                + " e.detected_by, e.is_location_unverified, e.latitude IS NOT NULL,"
                + " e.actor_guardian_id"
                + FROM_EVENTS);
    if (destinationId != null) {
      sql.append(" AND e.destination_id = :destinationId");
    }
    if (!types.isEmpty()) {
      sql.append(" AND t.code IN (:types)");
    }
    if (after != null) {
      sql.append(" AND (e.occurred_at, e.safety_event_id) ")
          .append(isAscending ? ">" : "<")
          .append(" (:afterAt, :afterId)");
    }
    String direction = isAscending ? "ASC" : "DESC";
    sql.append(" ORDER BY e.occurred_at ")
        .append(direction)
        .append(", e.safety_event_id ")
        .append(direction)
        .append(" LIMIT :limit");
    Query query = base(sql.toString(), childIds, from, to).setParameter("limit", limit);
    if (destinationId != null) {
      query.setParameter("destinationId", destinationId.value());
    }
    if (!types.isEmpty()) {
      query.setParameter("types", types.stream().map(Enum::name).toList());
    }
    if (after != null) {
      query
          .setParameter("afterAt", after.occurredAt())
          .setParameter("afterId", after.safetyEventId());
    }
    return ((List<?>) query.getResultList())
        .stream()
            .map(row -> (Object[]) row)
            .map(c ->
                new HistoryItem(
                    new SafetyEventId((UUID) c[0]),
                    SafetyEventType.valueOf((String) c[1]),
                    new ChildId((UUID) c[2]),
                    c[3] == null ? null : new DestinationId((UUID) c[3]),
                    JpaNotificationRepository.instant(c[4]),
                    (String) c[5],
                    (Boolean) c[6],
                    (Boolean) c[7],
                    c[8] == null ? null : new GuardianId((UUID) c[8])))
            .toList();
  }

  @Override
  public Map<SafetyEventType, Long> countByType(
      Collection<ChildId> childIds, Instant from, Instant to) {
    List<?> rows =
        base("SELECT t.code, count(*)" + FROM_EVENTS + " GROUP BY t.code", childIds, from, to)
            .getResultList();
    Map<SafetyEventType, Long> counts = new EnumMap<>(SafetyEventType.class);
    for (Object row : rows) {
      Object[] c = (Object[]) row;
      counts.put(SafetyEventType.valueOf((String) c[0]), ((Number) c[1]).longValue());
    }
    return counts;
  }

  /**
   * date_trunc sobre la hora local de la zona: 'week' empieza el lunes (ISO) y 'month' el día 1.
   */
  @Override
  public List<StatisticsBucket> countByPeriod(
      Collection<ChildId> childIds,
      @Nullable DestinationId destinationId,
      StatisticsBucket.Period period,
      ZoneId zone,
      Instant from,
      Instant to) {
    String sql =
        "SELECT CAST(date_trunc(:unit, e.occurred_at AT TIME ZONE :zone) AS date) AS bucket,"
            + " t.code, count(*)"
            + FROM_EVENTS
            + (destinationId == null ? "" : " AND e.destination_id = :destinationId")
            + " GROUP BY bucket, t.code ORDER BY bucket";
    Query query =
        base(sql, childIds, from, to)
            .setParameter("unit", period.name().toLowerCase(Locale.ROOT))
            .setParameter("zone", zone.getId());
    if (destinationId != null) {
      query.setParameter("destinationId", destinationId.value());
    }
    Map<LocalDate, Map<SafetyEventType, Long>> buckets = new LinkedHashMap<>();
    for (Object row : (List<?>) query.getResultList()) {
      Object[] c = (Object[]) row;
      LocalDate start = c[0] instanceof Date date ? date.toLocalDate() : (LocalDate) c[0];
      buckets
          .computeIfAbsent(start, ignored -> new EnumMap<>(SafetyEventType.class))
          .put(SafetyEventType.valueOf((String) c[1]), ((Number) c[2]).longValue());
    }
    return buckets.entrySet().stream()
        .map(entry -> new StatisticsBucket(entry.getKey(), entry.getValue()))
        .toList();
  }

  private Query base(String sql, Collection<ChildId> childIds, Instant from, Instant to) {
    return entityManager
        .createNativeQuery(sql)
        .setParameter("childIds", childIds.stream().map(ChildId::value).toList())
        .setParameter("from", from)
        .setParameter("to", to);
  }
}
