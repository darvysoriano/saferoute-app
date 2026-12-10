package mx.saferoute.app.feature.events.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Cuerpo JSON de GET /family-groups/{id}/events (docs/api/openapi.yaml). */
public final class HistoryDto {

  public @Nullable List<ItemDto> items;
  public @Nullable String nextCursor;
  public @Nullable String availableFrom;
  public boolean isRangeTruncated;

  public static final class ItemDto {
    public @Nullable String safetyEventId;
    public @Nullable String type;
    public @Nullable String childId;
    public @Nullable String destinationId;
    public @Nullable String occurredAt;
    public @Nullable String detectedBy;
    public boolean isLocationUnverified;
    public boolean hasLocation;
    public @Nullable String actorGuardianId;
  }
}
