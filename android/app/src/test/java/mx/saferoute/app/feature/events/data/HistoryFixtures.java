package mx.saferoute.app.feature.events.data;

import java.time.Instant;

/** Elementos de historial de ejemplo. */
final class HistoryFixtures {

  private HistoryFixtures() {}

  static HistoryDto.ItemDto item(String id, String type, String childId, String occurredAt) {
    HistoryDto.ItemDto item = new HistoryDto.ItemDto();
    item.safetyEventId = id;
    item.type = type;
    item.childId = childId;
    item.destinationId = "d1";
    item.occurredAt = occurredAt;
    item.detectedBy = "geofence";
    item.hasLocation = true;
    return item;
  }

  static HistoryEvent event(String id, EventType type, String childId, Instant occurredAt) {
    return new HistoryEvent(id, type, childId, "d1", occurredAt, null, false, false, null);
  }
}
