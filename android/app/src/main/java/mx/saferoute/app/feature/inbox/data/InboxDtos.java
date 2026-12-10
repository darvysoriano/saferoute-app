package mx.saferoute.app.feature.inbox.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Cuerpo JSON de GET /me/notifications (SDD §7.6; esquema InboxResponse). */
public final class InboxDtos {

  private InboxDtos() {}

  public static final class InboxDto {
    public @Nullable List<EntryDto> items;
    public @Nullable String nextCursor;
  }

  /** {@code status}: sent, pending, failed o skipped; {@code priority}: normal o high. */
  public static final class EntryDto {
    public @Nullable String notificationId;
    public @Nullable String safetyEventId;
    public @Nullable String type;
    public @Nullable String childId;
    public @Nullable String destinationId;
    public @Nullable String occurredAt;
    public @Nullable String priority;
    public @Nullable String status;
    public boolean isLocationUnverified;
    public @Nullable String readAt;
  }
}
