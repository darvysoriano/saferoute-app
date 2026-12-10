package mx.saferoute.app.feature.events.data;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.EventDao;
import mx.saferoute.app.core.data.EventEntity;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.core.network.RemoteException;
import org.jspecify.annotations.Nullable;

/**
 * Historial del grupo (RF-052). Cada página recibida se guarda en Room; sin red, la primera página
 * se arma con la caché y los mismos filtros, sin paginación. Métodos bloqueantes: se llaman desde
 * un hilo de fondo.
 */
@Singleton
public final class HistoryRepository {

  /** Retención del servidor (RNF-PRI-03): la caché no guarda más. */
  public static final Duration RETENTION = Duration.ofDays(30);

  public static final int PAGE_SIZE = 50;

  private final HistoryRemote remote;
  private final EventDao dao;
  private final Clock clock;

  @Inject
  public HistoryRepository(HistoryRemote remote, EventDao dao, Clock clock) {
    this.remote = remote;
    this.dao = dao;
    this.clock = clock;
  }

  public Loaded<HistoryPage> load(
      String familyGroupId, HistoryFilter filter, ZoneId zone, @Nullable String cursor) {
    try {
      HistoryPage page =
          HistoryMapper.toModel(remote.events(familyGroupId, filter, zone, cursor, PAGE_SIZE));
      dao.upsert(HistoryMapper.toEntities(familyGroupId, page.events()));
      dao.deleteOlderThan(retentionStart().toEpochMilli());
      return Loaded.fresh(page);
    } catch (IOException e) {
      if (cursor != null) {
        return Loaded.failed(RemoteException.errorOf(e));
      }
      return Loaded.cached(fromCache(familyGroupId, filter, zone), RemoteException.errorOf(e));
    }
  }

  private HistoryPage fromCache(String familyGroupId, HistoryFilter filter, ZoneId zone) {
    Instant start = retentionStart();
    Instant from = filter.from(zone);
    Instant to = filter.to(zone);
    long fromMillis = (from == null || from.isBefore(start) ? start : from).toEpochMilli();
    long toMillis = to == null ? Long.MAX_VALUE : to.toEpochMilli();
    List<String> types = filter.typeNames();
    List<EventEntity> entities =
        filter.isAscending()
            ? dao.findOldestFirst(
                familyGroupId,
                filter.childId(),
                filter.destinationId(),
                types.isEmpty(),
                types,
                fromMillis,
                toMillis,
                PAGE_SIZE)
            : dao.findNewestFirst(
                familyGroupId,
                filter.childId(),
                filter.destinationId(),
                types.isEmpty(),
                types,
                fromMillis,
                toMillis,
                PAGE_SIZE);
    return new HistoryPage(
        HistoryMapper.fromEntities(entities),
        null,
        start,
        from != null && from.isBefore(start));
  }

  private Instant retentionStart() {
    return clock.instant().minus(RETENTION);
  }
}
