package mx.saferoute.app.core.data;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Caché del historial; las consultas reproducen los filtros del API (RF-052). */
@Dao
public interface EventDao {

  String FILTER =
      " WHERE familyGroupId = :familyGroupId"
          + " AND (:childId IS NULL OR childId = :childId)"
          + " AND (:destinationId IS NULL OR destinationId = :destinationId)"
          + " AND (:isAnyType OR type IN (:types))"
          + " AND occurredAtMillis >= :fromMillis AND occurredAtMillis < :toMillis";

  @Upsert
  void upsert(List<EventEntity> events);

  @Query(
      "SELECT * FROM cached_event"
          + FILTER
          + " ORDER BY occurredAtMillis DESC, safetyEventId DESC LIMIT :limit")
  List<EventEntity> findNewestFirst(
      String familyGroupId,
      @Nullable String childId,
      @Nullable String destinationId,
      boolean isAnyType,
      List<String> types,
      long fromMillis,
      long toMillis,
      int limit);

  @Query(
      "SELECT * FROM cached_event"
          + FILTER
          + " ORDER BY occurredAtMillis ASC, safetyEventId ASC LIMIT :limit")
  List<EventEntity> findOldestFirst(
      String familyGroupId,
      @Nullable String childId,
      @Nullable String destinationId,
      boolean isAnyType,
      List<String> types,
      long fromMillis,
      long toMillis,
      int limit);

  /** Retención de 30 días (RNF-PRI-03): la caché no guarda más que el servidor. */
  @Query("DELETE FROM cached_event WHERE occurredAtMillis < :beforeMillis")
  int deleteOlderThan(long beforeMillis);
}
