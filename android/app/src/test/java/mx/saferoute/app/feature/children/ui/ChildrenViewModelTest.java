package mx.saferoute.app.feature.children.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import mx.saferoute.app.R;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Menores: alta, edición, baja y vinculación (RF-014 a RF-016, RF-019). */
public class ChildrenViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  @org.junit.Before
  public void signIn() {
    graph.signedIn();
  }

  private final TestGraph graph = new TestGraph();
  private final ChildrenViewModel viewModel =
      new ChildrenViewModel(graph.children, graph.session, graph.executors, TestGraph.CLOCK);

  private ChildrenUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void load_yGuardar() {
    viewModel.load();
    assertEquals(1, state().children().size());

    assertEquals(Integer.valueOf(R.string.field_name_invalid), viewModel.save(null, " ", ""));
    assertEquals(Integer.valueOf(R.string.field_birth_year_invalid), viewModel.save(null, "Leo", "abc"));
    assertEquals(Integer.valueOf(R.string.field_birth_year_invalid), viewModel.save(null, "Leo", "1999"));
    assertEquals(Integer.valueOf(R.string.field_birth_year_invalid), viewModel.save(null, "Leo", "2030"));
    assertNull(viewModel.save(null, "Leo", "2018"));
    assertEquals(2, state().children().size());
    assertNull(viewModel.save(FakeBackend.CHILD, "Sofía", ""));
  }

  @Test
  public void borrarDesvincularYCodigo() {
    viewModel.load();
    viewModel.unpair(FakeBackend.CHILD);
    viewModel.requestPairingCode(state().children().get(0));
    assertEquals("K7Q2M9", state().pairing().code());
    assertEquals("Sofía", state().pairingChildName());
    viewModel.dismissPairing();
    assertNull(state().pairing());
    viewModel.delete(FakeBackend.CHILD);
    assertEquals(0, state().children().size());
  }

  @Test
  public void errores_seMuestran() {
    graph.backend.failure = new IOException("sin red");
    viewModel.load();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    graph.backend.failure = FakeBackend.http(403, "PRV-001");
    assertNull(viewModel.save(null, "Leo", ""));
    assertEquals(Integer.valueOf(R.string.error_consent_required), state().error());
    viewModel.delete("c");
    assertNotNull(state().error());
    viewModel.requestPairingCode(new mx.saferoute.app.feature.children.data.Child("c", "Leo", null, false));
    assertNotNull(state().error());
  }

  @Test
  public void reloadFalla_trasGuardar() {
    viewModel.load();
    graph.backend.failure = null;
    FailingAfterFirst remote = new FailingAfterFirst(graph);
    remote.viewModel.save(null, "Leo", "");
    assertEquals(Integer.valueOf(R.string.error_offline), remote.viewModel.state().getValue().error());
  }

  @Test
  public void sinGrupo_noHaceNada() {
    CurrentFamilyGroup none = () -> null;
    ChildrenViewModel noGroup = new ChildrenViewModel(graph.children, none, graph.executors, TestGraph.CLOCK);
    noGroup.load();
    noGroup.delete("c");
    assertEquals(Integer.valueOf(R.string.dashboard_no_group), noGroup.save(null, "Leo", ""));
    assertEquals(0, noGroup.state().getValue().children().size());
  }

  /** La creación funciona pero la recarga posterior falla. */
  private static final class FailingAfterFirst {
    final ChildrenViewModel viewModel;

    FailingAfterFirst(TestGraph graph) {
      mx.saferoute.app.feature.children.data.ChildrenRemote remote =
          new mx.saferoute.app.feature.children.data.ChildrenRemote() {
            @Override
            public java.util.List<mx.saferoute.app.feature.children.data.ChildrenDtos.ChildDto> children(String g)
                throws IOException {
              throw new IOException("sin red");
            }

            @Override
            public mx.saferoute.app.feature.children.data.ChildrenDtos.ChildDto create(String g, String n, Integer y) {
              return FakeBackend.child("c-leo", n, y);
            }

            @Override
            public mx.saferoute.app.feature.children.data.ChildrenDtos.ChildDto update(String c, String n, Integer y) {
              return FakeBackend.child(c, n, y);
            }

            @Override
            public void delete(String childId) {}

            @Override
            public mx.saferoute.app.feature.children.data.ChildrenDtos.PairingCodeDto pairingCode(String c) {
              return null;
            }

            @Override
            public void unpair(String childId) {}
          };
      viewModel =
          new ChildrenViewModel(
              new mx.saferoute.app.feature.children.data.ChildrenRepository(remote, graph.dashboardDao),
              graph.session,
              graph.executors,
              TestGraph.CLOCK);
    }
  }
}
