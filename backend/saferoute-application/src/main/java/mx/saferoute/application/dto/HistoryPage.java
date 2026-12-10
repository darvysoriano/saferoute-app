package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Página del historial.
 *
 * @param availableFrom inicio de la retención: no hay eventos anteriores (30 días, RNF-PRI-03)
 * @param isRangeTruncated el rango pedido empezaba antes de la retención y se recortó (CU-16 3a)
 * @param nextCursor nulo en la última página
 */
public record HistoryPage(
    List<HistoryItem> items,
    @Nullable String nextCursor,
    Instant availableFrom,
    boolean isRangeTruncated) {

  public HistoryPage {
    items = List.copyOf(items);
  }
}
