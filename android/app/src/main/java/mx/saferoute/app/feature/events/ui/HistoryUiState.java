package mx.saferoute.app.feature.events.ui;

import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.feature.dashboard.data.NamedOption;
import mx.saferoute.app.feature.events.data.HistoryEvent;
import mx.saferoute.app.feature.events.data.HistoryFilter;
import mx.saferoute.app.feature.events.data.HistoryPage;
import org.jspecify.annotations.Nullable;

/**
 * Estado del historial (RF-052): filtros, eventos acumulados por páginas y opciones de los filtros.
 * {@code generation} cambia con cada filtro nuevo para descartar respuestas de filtros anteriores.
 */
public record HistoryUiState(
    boolean hasGroup,
    HistoryFilter filter,
    long generation,
    List<HistoryEvent> events,
    @Nullable String nextCursor,
    boolean isLoading,
    boolean isLoadingMore,
    boolean isFromCache,
    boolean isRangeTruncated,
    @Nullable LoadError error,
    List<NamedOption> children,
    List<NamedOption> destinations) {

  public static HistoryUiState initial(boolean hasGroup, HistoryFilter filter) {
    return new HistoryUiState(
        hasGroup, filter, 0, List.of(), null, false, false, false, false, null, List.of(),
        List.of());
  }

  /** Filtro nuevo o recarga: empieza desde la primera página. */
  public HistoryUiState loading(HistoryFilter newFilter) {
    return new HistoryUiState(
        hasGroup, newFilter, generation + 1, List.of(), null, true, false, false, false, null,
        children, destinations);
  }

  public HistoryUiState loadingMore() {
    return new HistoryUiState(
        hasGroup, filter, generation, events, nextCursor, isLoading, true, isFromCache,
        isRangeTruncated, null, children, destinations);
  }

  /** Hay otra página y no se está cargando ninguna. */
  public boolean canLoadMore() {
    return nextCursor != null && !isLoading && !isLoadingMore;
  }

  /**
   * Incorpora una página: la primera reemplaza, las siguientes se agregan sin repetir eventos. Una
   * respuesta de otra generación se ignora.
   */
  public HistoryUiState withPage(long requestGeneration, Loaded<HistoryPage> loaded) {
    if (requestGeneration != generation) {
      return this;
    }
    HistoryPage page = loaded.value();
    boolean isAppend = isLoadingMore;
    if (page == null) {
      return new HistoryUiState(
          hasGroup, filter, generation, events, isAppend ? nextCursor : null, false, false,
          isFromCache, isRangeTruncated, loaded.error(), children, destinations);
    }
    List<HistoryEvent> merged = new ArrayList<>(isAppend ? events : List.of());
    for (HistoryEvent event : page.events()) {
      if (merged.stream().noneMatch(e -> e.safetyEventId().equals(event.safetyEventId()))) {
        merged.add(event);
      }
    }
    return new HistoryUiState(
        hasGroup,
        filter,
        generation,
        List.copyOf(merged),
        page.nextCursor(),
        false,
        false,
        loaded.isFromCache(),
        page.isRangeTruncated(),
        loaded.error(),
        children,
        destinations);
  }

  public HistoryUiState withOptions(List<NamedOption> newChildren, List<NamedOption> newDestinations) {
    return new HistoryUiState(
        hasGroup, filter, generation, events, nextCursor, isLoading, isLoadingMore, isFromCache,
        isRangeTruncated, error, List.copyOf(newChildren), List.copyOf(newDestinations));
  }

  public boolean isEmpty() {
    return !isLoading && events.isEmpty();
  }
}
