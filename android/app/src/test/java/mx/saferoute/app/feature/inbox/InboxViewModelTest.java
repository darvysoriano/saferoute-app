package mx.saferoute.app.feature.inbox;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import java.util.List;
import mx.saferoute.app.R;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.notifications.NameDirectory;
import mx.saferoute.app.feature.events.data.EventType;
import mx.saferoute.app.feature.inbox.data.InboxDtos;
import mx.saferoute.app.feature.inbox.data.InboxEntry;
import mx.saferoute.app.feature.inbox.data.InboxMapper;
import mx.saferoute.app.feature.inbox.data.InboxRepository;
import mx.saferoute.app.feature.inbox.ui.InboxUiState;
import mx.saferoute.app.feature.inbox.ui.InboxViewModel;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.jspecify.annotations.Nullable;
import org.junit.Rule;
import org.junit.Test;

/** Eventos: bandeja, páginas y marca de lectura (RF-038 a RF-040). */
public class InboxViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final TestGraph graph = new TestGraph();
  private final NameDirectory names =
      new NameDirectory() {
        @Override
        public @Nullable String childName(String childId) {
          return FakeBackend.CHILD.equals(childId) ? "Sofía" : null;
        }

        @Override
        public @Nullable String destinationName(String destinationId) {
          return null;
        }

        @Override
        public java.time.@Nullable ZoneId destinationZone(String destinationId) {
          return null;
        }
      };
  private final InboxRepository repository = new InboxRepository(graph.backend.inbox, names);
  private final InboxViewModel viewModel = new InboxViewModel(repository, graph.executors, TestGraph.CLOCK);

  private InboxUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void carga_paginaYMarcaLeidoAlAbrir() {
    viewModel.load(null);

    assertEquals(2, state().entries().size());
    InboxEntry departure = state().entries().get(0);
    assertEquals(EventType.DEPARTURE, departure.type());
    assertEquals("Sofía", departure.childName());
    assertNull(departure.destinationName());
    assertTrue(departure.isHighPriority());
    assertFalse(departure.isRead());
    assertEquals(1, state().unreadCount());
    assertTrue(state().hasMore());

    viewModel.loadMore();
    assertEquals(3, state().entries().size());
    assertFalse(state().hasMore());
    viewModel.loadMore(); // Sin cursor no pide nada.
    assertEquals(1, graph.backend.calls.stream().filter(c -> c.equals("inbox:c-2")).count());

    viewModel.open(departure);
    assertTrue(state().entries().get(0).isRead());
    assertEquals(TestGraph.CLOCK.instant(), state().entries().get(0).readAt());
    assertEquals(List.of("n-1"), graph.backend.readNotifications);
    viewModel.open(state().entries().get(0)); // Ya leído: no repite la llamada.
    assertEquals(List.of("n-1"), graph.backend.readNotifications);
  }

  @Test
  public void desdeLaNotificacion_marcaLeidoElAvisoDelEvento() {
    viewModel.load("e-2");
    assertEquals(List.of("n-1"), graph.backend.readNotifications);
    assertEquals(0, state().unreadCount());

    viewModel.load(null); // El evento ya no está pendiente.
    assertEquals(List.of("n-1"), graph.backend.readNotifications);
  }

  @Test
  public void sinRed_muestraErrorYConservaLaLista() {
    viewModel.load(null);
    graph.backend.failure = new IOException("sin red");
    viewModel.loadMore();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertEquals(2, state().entries().size());
    viewModel.load(null);
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertEquals(LoadError.OFFLINE, repository.markRead("n-1").error());
  }

  @Test
  public void mapeo_descartaAvisosIncompletos() {
    InboxDtos.InboxDto dto = new InboxDtos.InboxDto();
    assertTrue(InboxMapper.toModel(dto, NameDirectory.EMPTY).entries().isEmpty());
    InboxDtos.EntryDto broken = new InboxDtos.EntryDto();
    broken.notificationId = "n";
    broken.safetyEventId = "e";
    broken.childId = "c";
    broken.occurredAt = "ayer";
    InboxDtos.EntryDto future = new InboxDtos.EntryDto();
    future.notificationId = "n2";
    future.safetyEventId = "e2";
    future.childId = "c";
    future.occurredAt = "2026-11-14T13:42:00Z";
    future.type = "TIPO_NUEVO";
    future.readAt = "no-es-fecha";
    dto.items = List.of(broken, future);
    List<InboxEntry> entries = InboxMapper.toModel(dto, NameDirectory.EMPTY).entries();
    assertEquals(1, entries.size());
    assertEquals(EventType.UNKNOWN, entries.get(0).type());
    assertNull(entries.get(0).childName());
    assertFalse(entries.get(0).isRead());
    InboxEntry read = entries.get(0).markedRead(TestGraph.CLOCK.instant());
    assertTrue(read.isRead());
    assertTrue(read == read.markedRead(java.time.Instant.EPOCH)); // Conserva la primera lectura.
  }
}
