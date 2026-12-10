package mx.saferoute.app.core.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** EventDao en memoria con la misma semántica de filtros y orden que las consultas Room. */
public class FakeEventDao implements EventDao {

  public final Map<String, EventEntity> rows = new LinkedHashMap<>();

  @Override
  public void upsert(List<EventEntity> events) {
    events.forEach(event -> rows.put(event.safetyEventId, event));
  }

  @Override
  public List<EventEntity> findNewestFirst(
      String familyGroupId, String childId, String destinationId, boolean isAnyType,
      List<String> types, long fromMillis, long toMillis, int limit) {
    return filter(familyGroupId, childId, destinationId, isAnyType, types, fromMillis, toMillis)
        .sorted(order().reversed())
        .limit(limit)
        .toList();
  }

  @Override
  public List<EventEntity> findOldestFirst(
      String familyGroupId, String childId, String destinationId, boolean isAnyType,
      List<String> types, long fromMillis, long toMillis, int limit) {
    return filter(familyGroupId, childId, destinationId, isAnyType, types, fromMillis, toMillis)
        .sorted(order())
        .limit(limit)
        .toList();
  }

  @Override
  public int deleteOlderThan(long beforeMillis) {
    List<String> old = new ArrayList<>();
    rows.values().stream()
        .filter(e -> e.occurredAtMillis < beforeMillis)
        .forEach(e -> old.add(e.safetyEventId));
    old.forEach(rows::remove);
    return old.size();
  }

  private Stream<EventEntity> filter(
      String familyGroupId, String childId, String destinationId, boolean isAnyType,
      List<String> types, long fromMillis, long toMillis) {
    return rows.values().stream()
        .filter(e -> e.familyGroupId.equals(familyGroupId))
        .filter(e -> childId == null || e.childId.equals(childId))
        .filter(e -> destinationId == null || Objects.equals(e.destinationId, destinationId))
        .filter(e -> isAnyType || types.contains(e.type))
        .filter(e -> e.occurredAtMillis >= fromMillis && e.occurredAtMillis < toMillis);
  }

  private static Comparator<EventEntity> order() {
    return Comparator.<EventEntity>comparingLong(e -> e.occurredAtMillis)
        .thenComparing(e -> e.safetyEventId);
  }
}
