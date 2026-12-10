package mx.saferoute.app.feature.events.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.util.List;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.feature.dashboard.data.NamedOption;
import mx.saferoute.app.feature.events.data.EventType;
import mx.saferoute.app.feature.events.data.HistoryEvent;
import mx.saferoute.app.feature.events.data.HistoryFilter;
import mx.saferoute.app.feature.events.data.HistoryPage;
import org.junit.Test;

/** Paginación y filtros del historial sin Android (RF-052). */
public class HistoryUiStateTest {

  private static HistoryEvent event(String id) {
    return new HistoryEvent(
        id, EventType.ARRIVAL, "c1", null, Instant.EPOCH, null, false, false, null);
  }

  private static Loaded<HistoryPage> page(String cursor, String... ids) {
    return Loaded.fresh(
        new HistoryPage(
            java.util.Arrays.stream(ids).map(HistoryUiStateTest::event).toList(),
            cursor,
            Instant.EPOCH,
            false));
  }

  @Test
  public void paginas_laPrimeraReemplazaYLasSiguientesSeAgreganSinRepetir() {
    HistoryUiState first =
        HistoryUiState.initial(true, HistoryFilter.ALL).loading(HistoryFilter.ALL);
    long generation = first.generation();
    assertTrue(first.isLoading());
    assertFalse(first.canLoadMore());

    HistoryUiState loaded = first.withPage(generation, page("p2", "e1", "e2"));
    assertEquals(2, loaded.events().size());
    assertTrue(loaded.canLoadMore());

    HistoryUiState more = loaded.loadingMore();
    assertFalse(more.canLoadMore());
    HistoryUiState appended = more.withPage(generation, page(null, "e2", "e3"));
    assertEquals(
        List.of("e1", "e2", "e3"),
        appended.events().stream().map(HistoryEvent::safetyEventId).toList());
    assertFalse(appended.canLoadMore());
    assertFalse(appended.isEmpty());
  }

  @Test
  public void filtroNuevo_descartaRespuestasDelAnterior() {
    HistoryUiState first =
        HistoryUiState.initial(true, HistoryFilter.ALL).loading(HistoryFilter.ALL);
    HistoryUiState second = first.loading(HistoryFilter.ALL.withChild("c1"));

    assertSame(second, second.withPage(first.generation(), page(null, "e1")));
    assertTrue(second.events().isEmpty());
    assertEquals("c1", second.filter().childId());
  }

  @Test
  public void errores_alCargarMasConservanLosEventosYElCursor() {
    HistoryUiState loaded =
        HistoryUiState.initial(true, HistoryFilter.ALL)
            .loading(HistoryFilter.ALL)
            .withPage(1, page("p2", "e1"));

    HistoryUiState failedMore =
        loaded.loadingMore().withPage(1, Loaded.failed(LoadError.OFFLINE));
    assertEquals(1, failedMore.events().size());
    assertEquals("p2", failedMore.nextCursor());
    assertEquals(LoadError.OFFLINE, failedMore.error());

    HistoryUiState failedFirst =
        loaded.loading(HistoryFilter.ALL).withPage(2, Loaded.failed(LoadError.SERVER));
    assertTrue(failedFirst.isEmpty());
    assertNull(failedFirst.nextCursor());
  }

  @Test
  public void cache_yOpciones_seReflejanEnElEstado() {
    HistoryUiState cached =
        HistoryUiState.initial(true, HistoryFilter.ALL)
            .loading(HistoryFilter.ALL)
            .withPage(
                1,
                Loaded.cached(
                    new HistoryPage(List.of(event("e1")), null, Instant.EPOCH, true),
                    LoadError.OFFLINE));
    assertTrue(cached.isFromCache());
    assertTrue(cached.isRangeTruncated());

    HistoryUiState withOptions =
        cached.withOptions(List.of(new NamedOption("c1", "Sofía")), List.of());
    assertEquals("Sofía", withOptions.children().get(0).name());
    assertEquals(cached.events(), withOptions.events());
  }
}
