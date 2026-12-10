package mx.saferoute.app.feature.inbox.data;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.notifications.NameDirectory;
import mx.saferoute.app.feature.events.data.EventType;
import mx.saferoute.app.feature.inbox.data.InboxDtos.EntryDto;
import mx.saferoute.app.feature.inbox.data.InboxDtos.InboxDto;
import org.jspecify.annotations.Nullable;

/** Conversión de la bandeja a modelo con los nombres de la caché. Un aviso incompleto se descarta. */
public final class InboxMapper {

  private InboxMapper() {}

  public static InboxPage toModel(InboxDto dto, NameDirectory names) {
    List<InboxEntry> entries = new ArrayList<>();
    if (dto.items != null) {
      for (EntryDto item : dto.items) {
        InboxEntry entry = toModel(item, names);
        if (entry != null) {
          entries.add(entry);
        }
      }
    }
    return new InboxPage(List.copyOf(entries), dto.nextCursor);
  }

  static @Nullable InboxEntry toModel(EntryDto item, NameDirectory names) {
    Instant occurredAt = parse(item.occurredAt);
    if (item.notificationId == null
        || item.safetyEventId == null
        || item.childId == null
        || occurredAt == null) {
      return null;
    }
    return new InboxEntry(
        item.notificationId,
        item.safetyEventId,
        EventType.from(item.type),
        item.childId,
        item.destinationId,
        names.childName(item.childId),
        item.destinationId == null ? null : names.destinationName(item.destinationId),
        occurredAt,
        "high".equals(item.priority),
        item.isLocationUnverified,
        parse(item.readAt));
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
