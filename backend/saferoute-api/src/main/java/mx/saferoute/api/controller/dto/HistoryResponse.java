package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.HistoryPage;
import org.jspecify.annotations.Nullable;

/**
 * Página del historial (RF-052). Sin nombres ni coordenadas: la app usa su caché para los nombres y
 * la vista de ubicaciones (RF-046) para los puntos.
 *
 * @param availableFrom inicio de la retención de 30 días
 * @param isRangeTruncated el rango pedido empezaba antes y se recortó (CU-16 3a)
 */
public record HistoryResponse(
    List<Item> items,
    @Nullable String nextCursor,
    Instant availableFrom,
    boolean isRangeTruncated) {

  /**
   * @param actorGuardianId tutor que consultó la ubicación (LOCATION_QUERY, RF-051)
   */
  @Schema(name = "HistoryItem")
  public record Item(
      UUID safetyEventId,
      String type,
      UUID childId,
      @Nullable UUID destinationId,
      Instant occurredAt,
      @Nullable String detectedBy,
      boolean isLocationUnverified,
      boolean hasLocation,
      @Nullable UUID actorGuardianId) {}

  public static HistoryResponse from(HistoryPage page) {
    return new HistoryResponse(
        page.items().stream().map(HistoryResponse::item).toList(),
        page.nextCursor(),
        page.availableFrom(),
        page.isRangeTruncated());
  }

  private static Item item(HistoryItem item) {
    return new Item(
        item.safetyEventId().value(),
        item.type().name(),
        item.childId().value(),
        item.destinationId() == null ? null : item.destinationId().value(),
        item.occurredAt(),
        item.detectedBy(),
        item.isLocationUnverified(),
        item.hasLocation(),
        item.actorGuardianId() == null ? null : item.actorGuardianId().value());
  }
}
