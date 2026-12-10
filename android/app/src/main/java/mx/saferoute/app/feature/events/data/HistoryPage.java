package mx.saferoute.app.feature.events.data;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Página del historial. {@code nextCursor} nulo = no hay más; una página de la caché nunca tiene
 * siguiente.
 */
public record HistoryPage(
    List<HistoryEvent> events,
    @Nullable String nextCursor,
    @Nullable Instant availableFrom,
    boolean isRangeTruncated) {}
