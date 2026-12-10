package mx.saferoute.app.feature.auth.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import mx.saferoute.app.R;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Enlaces del correo: verificación (RF-003) y nueva contraseña (RF-004). */
public class AccountLinkViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final TestGraph graph = new TestGraph();
  private final AccountLinkViewModel viewModel = new AccountLinkViewModel(graph.account, graph.executors);

  private AccountLinkUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void verificacion_seAplicaUnaSolaVez() {
    viewModel.verifyEmail(FakeBackend.EMAIL_TOKEN);
    viewModel.verifyEmail(FakeBackend.EMAIL_TOKEN);

    assertTrue(state().isDone());
    assertEquals(Integer.valueOf(R.string.link_email_verified), state().message());
    assertEquals(1, graph.backend.calls.stream().filter(c -> c.startsWith("verifyEmail")).count());
  }

  @Test
  public void verificacion_enlaceUsado_muestraError() {
    viewModel.verifyEmail("usado");
    assertFalse(state().isDone());
    assertEquals(Integer.valueOf(R.string.error_link_invalid), state().message());
  }

  @Test
  public void restablecimiento_validaLaReglaYAplica() {
    viewModel.resetPassword(FakeBackend.EMAIL_TOKEN, "corta");
    assertEquals(Integer.valueOf(R.string.field_password_rule), state().passwordError());
    assertTrue(graph.backend.calls.isEmpty());

    viewModel.resetPassword("vencido", "Nueva2026");
    assertEquals(Integer.valueOf(R.string.error_link_invalid), state().message());

    viewModel.resetPassword(FakeBackend.EMAIL_TOKEN, "Nueva2026");
    assertTrue(state().isDone());
    assertNull(state().passwordError());
    assertEquals(Integer.valueOf(R.string.link_password_changed), state().message());
  }
}
