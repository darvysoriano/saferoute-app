package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Filtros del historial (RF-052, CU-16): menor, destino, tipos y rango de fechas, con orden y
 * paginación por cursor.
 *
 * @param types nombres de SafetyEventType; vacío = todos
 * @param from inicio inclusivo; nulo = el inicio de la retención (30 días)
 * @param to fin exclusivo; nulo = sin límite superior
 * @param cursor opaco, devuelto por la página anterior
 */
public record HistoryQuery(
    @Nullable UUID childId,
    @Nullable UUID destinationId,
    Set<String> types,
    @Nullable Instant from,
    @Nullable Instant to,
    boolean isAscending,
    @Nullable String cursor,
    int limit) {

  public HistoryQuery {
    types = Set.copyOf(types);
  }
}
