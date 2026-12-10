package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import mx.saferoute.application.dto.InboxItem;
import mx.saferoute.application.dto.InboxPage;
import org.jspecify.annotations.Nullable;

/**
 * Bandeja del tutor (GET /me/notifications), paginada por cursor (SDD §7.1). Sin nombres de menores
 * ni de destinos: la app los resuelve con su caché, igual que en el push (RF-038).
 */
public record InboxResponse(List<Item> items, @Nullable String nextCursor) {

  /**
   * @param status sent, pending, failed o skipped: un aviso desactivado sigue en la bandeja
   * @param priority normal o high
   */
  @Schema(name = "InboxEntry")
  public record Item(
      UUID notificationId,
      UUID safetyEventId,
      String type,
      UUID childId,
      @Nullable UUID destinationId,
      Instant occurredAt,
      String priority,
      String status,
      boolean isLocationUnverified,
      @Nullable Instant readAt) {}

  public static InboxResponse from(InboxPage page) {
    return new InboxResponse(
        page.items().stream().map(InboxResponse::item).toList(),
        page.nextCursor() == null ? null : page.nextCursor().value().toString());
  }

  private static Item item(InboxItem item) {
    return new Item(
        item.notificationId().value(),
        item.safetyEventId().value(),
        item.type().name(),
        item.childId().value(),
        item.destinationId() == null ? null : item.destinationId().value(),
        item.occurredAt(),
        item.priority().name().toLowerCase(Locale.ROOT),
        item.status().name().toLowerCase(Locale.ROOT),
        item.isLocationUnverified(),
        item.readAt());
  }
}
