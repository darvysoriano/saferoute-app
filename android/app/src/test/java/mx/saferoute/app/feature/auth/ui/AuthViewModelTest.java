package mx.saferoute.app.feature.auth.ui;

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

/** Inicio de sesión, registro y recuperación (RF-001, RF-004, RF-005, RF-060). */
public class AuthViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final TestGraph graph = new TestGraph();
  private final AuthViewModel viewModel = new AuthViewModel(graph.account, graph.executors);

  private AuthUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void login_validaYIniciaSesion() {
    viewModel.login("no-es-correo", "");
    assertEquals(Integer.valueOf(R.string.field_email_invalid), state().emailError());
    assertEquals(Integer.valueOf(R.string.field_required), state().passwordError());

    viewModel.login("laura@example.com", "otra");
    assertEquals(Integer.valueOf(R.string.error_credentials), state().error());

    viewModel.login("laura@example.com", "Escuela2026");
    assertNull(state().error());
    assertFalse(state().isLoading());
    assertTrue(graph.session.signedIn().getValue());
  }

  @Test
  public void register_exigeAvisoYReglas() {
    viewModel.register("", "x", "corta", true);
    assertEquals(Integer.valueOf(R.string.field_name_invalid), state().nameError());
    assertEquals(Integer.valueOf(R.string.field_password_rule), state().passwordError());
    assertEquals(Integer.valueOf(R.string.field_accept_notice), state().consentError());

    viewModel.loadNotice();
    viewModel.loadNotice();
    assertEquals(FakeBackend.NOTICE, viewModel.notice().version());
    viewModel.register("Ana", "ana@example.com", "Escuela2026", false);
    assertEquals(Integer.valueOf(R.string.field_accept_notice), state().consentError());

    viewModel.register("Ana", "ana@example.com", "Escuela2026", true);
    assertNull(state().error());
    assertTrue(graph.backend.calls.contains("register"));
    assertEquals(1, graph.backend.calls.stream().filter("notice"::equals).count());

    graph.backend.failure = FakeBackend.http(409, "AUT-004");
    viewModel.register("Ana", "ana@example.com", "Escuela2026", true);
    assertEquals(Integer.valueOf(R.string.error_email_taken), state().error());
  }

  @Test
  public void loadNotice_sinRed_muestraError() {
    graph.backend.failure = new IOException("sin red");
    viewModel.loadNotice();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    assertNull(state().notice());
  }

  @Test
  public void forgotPassword_validaYAvisa() {
    viewModel.forgotPassword("x");
    assertEquals(Integer.valueOf(R.string.field_email_invalid), state().emailError());
    viewModel.forgotPassword("laura@example.com");
    assertEquals(Integer.valueOf(R.string.auth_reset_sent), state().info());
    graph.backend.failure = new IOException("sin red");
    viewModel.forgotPassword("laura@example.com");
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
  }

  @Test
  public void credentialRules_correoContrasenaYNombre() {
    assertTrue(CredentialRules.isValidEmail(" laura@example.com "));
    assertFalse(CredentialRules.isValidEmail("laura@example"));
    assertTrue(CredentialRules.isValidPassword("Escuela2026"));
    assertFalse(CredentialRules.isValidPassword("escuelaaa"));
    assertFalse(CredentialRules.isValidPassword("12345678"));
    assertFalse(CredentialRules.isValidPassword("a1"));
    assertFalse(CredentialRules.isValidPassword("a1".repeat(65)));
    assertTrue(CredentialRules.isValidName(" Ana "));
    assertFalse(CredentialRules.isValidName("  "));
    assertFalse(CredentialRules.isValidName("x".repeat(51)));
  }

  @Test
  public void google_iniciaSesionOPideElAvisoParaCuentaNueva() {
    viewModel.signInWithGoogle("token-falso", false);
    assertEquals(Integer.valueOf(R.string.error_credentials), state().error());

    graph.backend.isGoogleAccountNew = true;
    viewModel.signInWithGoogle(FakeBackend.GOOGLE_ID_TOKEN, true); // Sin aviso cargado no se envía.
    assertEquals(Integer.valueOf(R.string.auth_google_needs_notice), state().error());

    viewModel.loadNotice();
    viewModel.signInWithGoogle(FakeBackend.GOOGLE_ID_TOKEN, true);
    assertNull(state().error());
    assertTrue(graph.session.signedIn().getValue());
  }

  @Test
  public void google_cancelado_sinMensaje_yFallo_conMensaje() {
    viewModel.googleFailed(true);
    assertNull(state().error());
    viewModel.googleFailed(false);
    assertEquals(Integer.valueOf(R.string.auth_google_failed), state().error());
  }
}
