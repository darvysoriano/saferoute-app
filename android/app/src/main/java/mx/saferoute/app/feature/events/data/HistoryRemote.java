package mx.saferoute.app.feature.events.data;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import mx.saferoute.app.core.network.ApiCalls;
import org.jspecify.annotations.Nullable;

/** Fuente remota del historial; aísla Retrofit del repositorio. */
public interface HistoryRemote {

  HistoryDto events(
      String familyGroupId, HistoryFilter filter, ZoneId zone, @Nullable String cursor, int limit)
      throws IOException;

  static HistoryRemote of(HistoryApi api) {
    return (familyGroupId, filter, zone, cursor, limit) ->
        ApiCalls.execute(
            api.events(
                familyGroupId,
                filter.childId(),
                filter.destinationId(),
                filter.typeNames(),
                text(filter.from(zone)),
                text(filter.to(zone)),
                filter.sort(),
                cursor,
                limit));
  }

  private static @Nullable String text(@Nullable Instant instant) {
    return instant == null ? null : instant.toString();
  }
}
