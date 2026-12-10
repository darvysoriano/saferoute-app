package mx.saferoute.app.feature.destinations.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import mx.saferoute.app.R;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.feature.destinations.data.Destination;
import mx.saferoute.app.feature.destinations.data.DestinationForm;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Lista, pausa, borrado y guardado de destinos (RF-020 a RF-027). */
public class DestinationsViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  @org.junit.Before
  public void signIn() {
    graph.signedIn();
  }

  private final TestGraph graph = new TestGraph();
  private final DestinationsViewModel viewModel =
      new DestinationsViewModel(graph.destinations, graph.children, graph.session, graph.executors);

  private DestinationsUiState state() {
    return viewModel.state().getValue();
  }

  private static DestinationForm form() {
    return new DestinationForm(
        "Casa", "home", null, "19.4", "-99.1", 150, "UTC", Set.of(FakeBackend.CHILD),
        new DestinationForm.Schedule(EnumSet.of(DayOfWeek.MONDAY), "07:00", "08:00", "", 15));
  }

  @Test
  public void load_pausaYBorrado() {
    viewModel.load();
    Destination school = state().destinations().get(0);
    assertEquals("Sofía", state().childNames(school));
    assertEquals(school, state().find(FakeBackend.DESTINATION));
    assertNull(state().find("otro"));

    viewModel.setPaused(school, true);
    assertTrue(state().destinations().get(0).isPaused());
    viewModel.delete(state().destinations().get(0));
    assertTrue(state().destinations().isEmpty());
  }

  @Test
  public void save_validaYEnviaYAvisa() {
    DestinationForm invalid = DestinationForm.empty("UTC");
    assertFalse(viewModel.save(null, invalid).isEmpty());
    assertFalse(viewModel.saved().getValue());

    assertTrue(viewModel.save(null, form()).isEmpty());
    assertTrue(viewModel.saved().getValue());
    assertEquals(2, state().destinations().size());
    viewModel.consumeSaved();
    assertFalse(viewModel.saved().getValue());
  }

  @Test
  public void errores_seMuestran() {
    graph.backend.failure = FakeBackend.http(409, "DST-002");
    assertTrue(viewModel.save(null, form()).isEmpty());
    assertEquals(Integer.valueOf(R.string.error_destination_limit), state().error());
    graph.backend.failure = new IOException("sin red");
    viewModel.load();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    viewModel.delete(new Destination("d", "X", "other", null, 0, 0, 150, "UTC", java.util.List.of(), null, "active", false));
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertEquals("", state().childNames(new Destination("d", "X", "other", null, 0, 0, 150, "UTC", java.util.List.of(), null, "active", false)));
  }

  @Test
  public void sinGrupo_noEnvia() {
    CurrentFamilyGroup none = () -> null;
    DestinationsViewModel noGroup = new DestinationsViewModel(graph.destinations, graph.children, none, graph.executors);
    noGroup.load();
    noGroup.delete(new Destination("d", "X", "other", null, 0, 0, 150, "UTC", java.util.List.of(), null, "active", false));
    assertTrue(noGroup.save(null, form()).isEmpty());
    assertTrue(graph.backend.calls.isEmpty());
  }

  @Test
  public void scheduleFormatter_resumeDiasYVentana() {
    DestinationForm.Schedule schedule =
        new DestinationForm.Schedule(EnumSet.of(DayOfWeek.FRIDAY, DayOfWeek.MONDAY), "07:00", "14:00", "", 15);
    assertEquals("lun, vie · 07:00–14:00", ScheduleFormatter.summary(schedule, Locale.forLanguageTag("es-MX")));
    assertEquals("", ScheduleFormatter.summary(null, Locale.ROOT));
    assertEquals(R.string.field_outside_window, DestinationEditorFragment.message(DestinationForm.Problem.OUTSIDE_WINDOW));
    assertEquals(R.string.field_required, DestinationEditorFragment.message(DestinationForm.Problem.REQUIRED));
    assertEquals(R.string.field_out_of_range, DestinationEditorFragment.message(DestinationForm.Problem.OUT_OF_RANGE));
    assertEquals(R.string.field_invalid_format, DestinationEditorFragment.message(DestinationForm.Problem.INVALID_FORMAT));
  }
}
