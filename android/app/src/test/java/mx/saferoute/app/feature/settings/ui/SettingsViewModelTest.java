package mx.saferoute.app.feature.settings.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.Preference;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Ajustes: perfil, preferencias, sesión y eliminación (RF-006, RF-053, RF-054). */
public class SettingsViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  @org.junit.Before
  public void signIn() {
    graph.signedIn();
  }

  private final TestGraph graph = new TestGraph();
  private final SettingsViewModel viewModel = new SettingsViewModel(graph.account, graph.executors);

  private SettingsUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void load_yCambiarPreferencias() {
    graph.backend.preferences.add(destinationPreference());
    viewModel.load();
    assertEquals("Laura", state().profile().displayName());
    assertEquals(2, state().globalPreferences().size());

    Preference arrival = state().globalPreferences().get(0);
    viewModel.change(arrival.withEnabled(false));
    Preference saved =
        state().preferences().stream().filter(p -> p.eventType().equals("ARRIVAL")).findFirst().orElseThrow();
    assertFalse(saved.isEnabled());
  }

  @Test
  public void renombrarYVerificar() {
    viewModel.load();
    assertEquals(Integer.valueOf(R.string.field_name_invalid), viewModel.rename(" "));
    assertNull(viewModel.rename("Laura M."));
    assertEquals("Laura M.", state().profile().displayName());
    viewModel.resendVerification();
    assertEquals(Integer.valueOf(R.string.settings_verification_sent), state().info());
  }

  @Test
  public void eliminarYCerrarSesion() {
    viewModel.deleteAccount("");
    assertEquals(Integer.valueOf(R.string.field_required), state().error());
    viewModel.deleteAccount("otra");
    assertEquals(Integer.valueOf(R.string.error_credentials), state().error());
    viewModel.deleteAccount("Escuela2026");
    assertNull(graph.session.session());

    graph.signedIn();
    viewModel.signOut();
    assertNull(graph.session.session());
  }

  @Test
  public void errores_seMuestran() {
    graph.backend.failure = new IOException("sin red");
    viewModel.load();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    viewModel.change(new Preference(null, "ARRIVAL", true, false, true));
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertNull(viewModel.rename("Laura"));
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    viewModel.resendVerification();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertTrue(state().globalPreferences().isEmpty());
  }

  private static mx.saferoute.app.core.account.AccountDtos.PreferenceDto destinationPreference() {
    mx.saferoute.app.core.account.AccountDtos.PreferenceDto dto = FakeBackend.preference("RETURN", true, false);
    dto.destinationId = FakeBackend.DESTINATION;
    return dto;
  }
}
