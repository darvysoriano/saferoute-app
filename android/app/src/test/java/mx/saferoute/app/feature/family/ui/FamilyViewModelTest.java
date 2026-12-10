package mx.saferoute.app.feature.family.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import mx.saferoute.app.R;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Tutores, invitación y revocación (RF-011, RF-012). */
public class FamilyViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final TestGraph graph = new TestGraph();
  private final FamilyViewModel viewModel = new FamilyViewModel(graph.family, graph.session, graph.executors);

  private FamilyUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void sinGrupo_noCarga() {
    viewModel.load();
    viewModel.invite();
    viewModel.revoke("g");
    assertTrue(graph.backend.calls.isEmpty());
  }

  @Test
  public void cargaInvitaYRevoca() {
    graph.signedIn();
    viewModel.load();
    assertTrue(state().isOwner());
    assertEquals(2, state().group().members().size());

    viewModel.invite();
    assertEquals("saferoute://invitations/accept?token=abc", state().inviteUrl());
    viewModel.inviteShown();
    assertNull(state().inviteUrl());

    viewModel.revoke("g-jorge");
    assertTrue(graph.backend.calls.contains("revoke:g-jorge"));
  }

  @Test
  public void errores_seMuestran() {
    graph.signedIn();
    graph.backend.failure = FakeBackend.http(403, "FAM-003");
    viewModel.revoke("g-jorge");
    assertEquals(Integer.valueOf(R.string.error_owner_only), state().error());
    viewModel.invite();
    assertEquals(Integer.valueOf(R.string.error_owner_only), state().error());
    graph.backend.failure = new IOException("sin red");
    viewModel.load();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertFalse(state().isOwner());
  }

  @Test
  public void renombrar_soloConNombreYRecarga() {
    graph.signedIn();
    viewModel.load();
    viewModel.rename("  ");
    assertFalse(graph.backend.calls.stream().anyMatch(call -> call.startsWith("renameGroup")));

    viewModel.rename("  Familia Soto ");

    assertTrue(graph.backend.calls.contains("renameGroup:Familia Soto"));
    assertEquals("Familia Soto", state().group().name());
    graph.backend.failure = FakeBackend.http(403, "FAM-003");
    viewModel.rename("Otra");
    assertEquals(Integer.valueOf(R.string.error_owner_only), state().error());
  }
}
