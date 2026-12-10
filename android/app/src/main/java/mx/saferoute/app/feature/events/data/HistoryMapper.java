package mx.saferoute.app.feature.events.data;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.data.EventEntity;
import org.jspecify.annotations.Nullable;

/** Conversión entre JSON, modelo y caché del historial. Un elemento incompleto se descarta. */
public final class HistoryMapper {

  private HistoryMapper() {}

  public static HistoryPage toModel(HistoryDto dto) {
    List<HistoryEvent> events = new ArrayList<>();
    if (dto.items != null) {
      for (HistoryDto.ItemDto item : dto.items) {
        HistoryEvent event = toModel(item);
        if (event != null) {
          events.add(event);
        }
      }
    }
    return new HistoryPage(
        List.copyOf(events), dto.nextCursor, parse(dto.availableFrom), dto.isRangeTruncated);
  }

  static @Nullable HistoryEvent toModel(HistoryDto.ItemDto item) {
    Instant occurredAt = parse(item.occurredAt);
    if (item.safetyEventId == null || item.childId == null || occurredAt == null) {
      return null;
    }
    return new HistoryEvent(
        item.safetyEventId,
        EventType.from(item.type),
        item.childId,
        item.destinationId,
        occurredAt,
        item.detectedBy,
        item.isLocationUnverified,
        item.hasLocation,
        item.actorGuardianId);
  }

  public static List<EventEntity> toEntities(String familyGroupId, List<HistoryEvent> events) {
    List<EventEntity> entities = new ArrayList<>();
    for (HistoryEvent event : events) {
      if (event.type() == EventType.UNKNOWN) {
        continue; // Sin su nombre real la caché no podría filtrarlo.
      }
      EventEntity entity = new EventEntity();
      entity.safetyEventId = event.safetyEventId();
      entity.familyGroupId = familyGroupId;
      entity.childId = event.childId();
      entity.type = event.type().name();
      entity.destinationId = event.destinationId();
      entity.occurredAtMillis = event.occurredAt().toEpochMilli();
      entity.detectedBy = event.detectedBy();
      entity.isLocationUnverified = event.isLocationUnverified();
      entity.hasLocation = event.hasLocation();
      entity.actorGuardianId = event.actorGuardianId();
      entities.add(entity);
    }
    return entities;
  }

  public static List<HistoryEvent> fromEntities(List<EventEntity> entities) {
    List<HistoryEvent> events = new ArrayList<>();
    for (EventEntity entity : entities) {
      events.add(
          new HistoryEvent(
              entity.safetyEventId,
              EventType.from(entity.type),
              entity.childId,
              entity.destinationId,
              Instant.ofEpochMilli(entity.occurredAtMillis),
              entity.detectedBy,
              entity.isLocationUnverified,
              entity.hasLocation,
              entity.actorGuardianId));
    }
    return List.copyOf(events);
  }

  private static @Nullable Instant parse(@Nullable String value) {
    if (value == null) {
      return null;
    }
    try {
      return Instant.parse(value);
    } catch (DateTimeException e) {
      return null;
    }
  }
}
