package mx.saferoute.app.feature.events.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.data.FakeEventDao;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.core.network.RemoteException;
import org.junit.Test;

/** Historial con caché Room para consultarlo sin red (RF-052). */
public class HistoryRepositoryTest {

  private static final Instant NOW = Instant.parse("2026-11-09T18:00:00Z");
  private static final ZoneId UTC = ZoneOffset.UTC;

  private final FakeRemote remote = new FakeRemote();
  private final FakeEventDao dao = new FakeEventDao();
  private final HistoryRepository repository =
      new HistoryRepository(remote, dao, Clock.fixed(NOW, UTC));

  @Test
  public void load_conRed_guardaLaPaginaYPurgaLoVencido() {
    remote.items.add(HistoryFixtures.item("e1", "ARRIVAL", "c1", "2026-11-09T13:40:00Z"));
    remote.nextCursor = "next";
    var old = new mx.saferoute.app.core.data.EventEntity();
    old.safetyEventId = "viejo";
    old.familyGroupId = "g";
    old.occurredAtMillis = NOW.minus(HistoryRepository.RETENTION).minusSeconds(1).toEpochMilli();
    dao.rows.put("viejo", old);

    Loaded<HistoryPage> loaded = repository.load("g", HistoryFilter.ALL, UTC, null);

    assertFalse(loaded.isFromCache());
    assertEquals("next", loaded.value().nextCursor());
    assertEquals(HistoryRepository.PAGE_SIZE, remote.lastLimit);
    assertTrue(dao.rows.containsKey("e1"));
    assertFalse(dao.rows.containsKey("viejo"));
  }

  @Test
  public void load_sinRed_armaLaPrimeraPaginaConLaCacheYLosFiltros() {
    remote.items.add(HistoryFixtures.item("e1", "ARRIVAL", "c1", "2026-11-08T13:40:00Z"));
    remote.items.add(HistoryFixtures.item("e2", "DEPARTURE", "c1", "2026-11-09T20:00:00Z"));
    remote.items.add(HistoryFixtures.item("e3", "ARRIVAL", "c2", "2026-11-09T13:40:00Z"));
    remote.items.add(HistoryFixtures.item("e4", "ARRIVAL", "c1", "2026-11-09T13:40:00Z"));
    repository.load("g", HistoryFilter.ALL, UTC, null);
    remote.failure = new IOException("sin red");

    HistoryFilter arrivalsOfSofia =
        HistoryFilter.ALL.withChild("c1").toggle(EventType.Category.ARRIVALS);
    Loaded<HistoryPage> newest = repository.load("g", arrivalsOfSofia, UTC, null);
    Loaded<HistoryPage> oldest =
        repository.load("g", arrivalsOfSofia.withAscending(true), UTC, null);
    Loaded<HistoryPage> today =
        repository.load(
            "g", HistoryFilter.ALL.withDates(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 9)), UTC, null);

    assertTrue(newest.isFromCache());
    assertEquals(LoadError.OFFLINE, newest.error());
    assertEquals(List.of("e4", "e1"), ids(newest));
    assertEquals(List.of("e1", "e4"), ids(oldest));
    assertNull(newest.value().nextCursor());
    assertEquals(List.of("e2", "e4", "e3"), ids(today));
  }

  @Test
  public void load_sinRedConInicioAnteriorALaRetencion_indicaRecorte() {
    remote.failure = new IOException("sin red");

    Loaded<HistoryPage> loaded =
        repository.load(
            "g", HistoryFilter.ALL.withDates(LocalDate.of(2026, 9, 1), null), UTC, null);

    assertTrue(loaded.value().isRangeTruncated());
    assertEquals(NOW.minus(HistoryRepository.RETENTION), loaded.value().availableFrom());
  }

  @Test
  public void load_paginaSiguienteSinRed_fallaSinCache() {
    remote.failure = new RemoteException(503, "HTTP 503");

    Loaded<HistoryPage> loaded = repository.load("g", HistoryFilter.ALL, UTC, "cursor");

    assertNull(loaded.value());
    assertEquals(LoadError.SERVER, loaded.error());
  }

  private static List<String> ids(Loaded<HistoryPage> loaded) {
    return loaded.value().events().stream().map(HistoryEvent::safetyEventId).toList();
  }

  private static final class FakeRemote implements HistoryRemote {
    final List<HistoryDto.ItemDto> items = new ArrayList<>();
    String nextCursor;
    IOException failure;
    int lastLimit;

    @Override
    public HistoryDto events(
        String familyGroupId, HistoryFilter filter, ZoneId zone, String cursor, int limit)
        throws IOException {
      if (failure != null) {
        throw failure;
      }
      lastLimit = limit;
      HistoryDto dto = new HistoryDto();
      dto.items = List.copyOf(items);
      dto.nextCursor = nextCursor;
      dto.availableFrom = NOW.minus(HistoryRepository.RETENTION).toString();
      return dto;
    }
  }
}
