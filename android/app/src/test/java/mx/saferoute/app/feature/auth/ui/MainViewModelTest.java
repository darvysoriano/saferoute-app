package mx.saferoute.app.feature.auth.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.io.IOException;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestGraph;
import org.junit.Rule;
import org.junit.Test;

/** Flujo de arranque: sesión, consentimiento y grupo (SDD §5.3; RF-013, RF-061). */
public class MainViewModelTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final TestGraph graph = new TestGraph();
  private final MainViewModel viewModel =
      new MainViewModel(graph.account, graph.family, graph.session, graph.deviceSession, graph.executors);

  private MainUiState state() {
    return viewModel.state().getValue();
  }

  @Test
  public void sinSesion_iniciaSesion() {
    viewModel.onSessionChanged(false);
    assertEquals(AppScreen.SIGN_IN, state().screen());
  }

  @Test
  public void conSesionYUnGrupo_entraAInicio() {
    graph.signedIn();
    graph.session.selectGroup(null);
    viewModel.onSessionChanged(true);
    assertEquals(AppScreen.HOME, state().screen());
    assertEquals(FakeBackend.GROUP, graph.session.familyGroupId());
  }

  @Test
  public void consentimientoPendiente_pideAceptarYContinua() {
    graph.signedIn();
    graph.backend.pendingConsents.add(Profile.CHILD_LOCATION);
    viewModel.onSessionChanged(true);
    assertEquals(AppScreen.CONSENT, state().screen());

    viewModel.acceptConsents();

    assertEquals(AppScreen.HOME, state().screen());
    assertTrue(graph.backend.calls.contains("consents"));
  }

  @Test
  public void acceptConsents_falla_muestraError() {
    graph.signedIn();
    graph.backend.pendingConsents.add(Profile.CHILD_LOCATION);
    viewModel.onSessionChanged(true);
    graph.backend.failure = FakeBackend.http(403, "PRV-001");
    viewModel.acceptConsents();
    assertEquals(Integer.valueOf(R.string.error_consent_required), state().error());
  }

  @Test
  public void acceptConsents_sinPerfil_reevalua() {
    graph.signedIn();
    viewModel.acceptConsents();
    assertEquals(AppScreen.HOME, state().screen());
  }

  @Test
  public void variosGrupos_muestraElSelectorYElige() {
    graph.signedIn();
    graph.session.selectGroup("fg-otro");
    graph.backend.groups.add(FakeBackend.group("fg-2", "Abuelos", "member"));
    viewModel.onSessionChanged(true);
    assertEquals(AppScreen.GROUP_PICKER, state().screen());
    assertEquals(2, state().groups().size());
    assertNull(graph.session.familyGroupId());

    viewModel.selectGroup("fg-2");

    assertEquals(AppScreen.HOME, state().screen());
    assertEquals("fg-2", graph.session.familyGroupId());
  }

  @Test
  public void sinGrupos_muestraElSelectorConAviso() {
    graph.signedIn();
    graph.session.selectGroup(null);
    graph.backend.groups.clear();
    viewModel.onSessionChanged(true);
    assertEquals(AppScreen.GROUP_PICKER, state().screen());
    assertEquals(Integer.valueOf(R.string.family_no_groups), state().error());
  }

  @Test
  public void sinRed_conGrupoEntraConLaCacheYSinGrupoMuestraError() {
    graph.signedIn();
    graph.backend.failure = new IOException("sin red");
    viewModel.onSessionChanged(true);
    assertEquals(AppScreen.HOME, state().screen());

    graph.session.selectGroup(null);
    viewModel.refresh();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
  }

  @Test
  public void sesionRechazada_vuelveAlInicioDeSesion() {
    graph.signedIn();
    graph.backend.failure = FakeBackend.http(401, "AUT-001");
    viewModel.onSessionChanged(true);
    assertEquals(AppScreen.SIGN_IN, state().screen());
    assertNull(graph.session.session());
  }

  @Test
  public void gruposSinRed_trasElPerfil() {
    graph.signedIn();
    FailingGroups failing = new FailingGroups(graph);
    failing.viewModel.onSessionChanged(true);
    assertEquals(AppScreen.HOME, failing.viewModel.state().getValue().screen());
    graph.session.selectGroup(null);
    failing.viewModel.refresh();
    assertEquals(Integer.valueOf(R.string.error_offline), failing.viewModel.state().getValue().error());
  }

  @Test
  public void switchGroupYSignOut() {
    graph.signedIn();
    viewModel.switchGroup();
    assertEquals(AppScreen.GROUP_PICKER, state().screen());
    graph.backend.failure = new IOException("sin red");
    viewModel.switchGroup();
    assertEquals(Integer.valueOf(R.string.error_offline), state().error());
    graph.backend.failure = null;
    viewModel.signOut();
    assertNull(graph.session.session());
  }

  /** Perfil correcto pero la lista de grupos falla. */
  private static final class FailingGroups {
    final MainViewModel viewModel;

    FailingGroups(TestGraph graph) {
      mx.saferoute.app.feature.family.data.FamilyRepository groups =
          new mx.saferoute.app.feature.family.data.FamilyRepository(
              new mx.saferoute.app.feature.family.data.FamilyRemote() {
                @Override
                public mx.saferoute.app.feature.family.data.FamilyDtos.GroupDetailDto rename(String id, String name)
                    throws java.io.IOException {
                  return graph.backend.family.rename(id, name);
                }

                @Override
                public mx.saferoute.app.feature.family.data.FamilyDtos.GroupSummaryDto accept(String token)
                    throws java.io.IOException {
                  return graph.backend.family.accept(token);
                }

                @Override
                public java.util.List<mx.saferoute.app.feature.family.data.FamilyDtos.GroupSummaryDto> groups()
                    throws IOException {
                  throw new IOException("sin red");
                }

                @Override
                public mx.saferoute.app.feature.family.data.FamilyDtos.GroupDetailDto group(String id) {
                  return null;
                }

                @Override
                public mx.saferoute.app.feature.family.data.FamilyDtos.InvitationDto invite(String id) {
                  return null;
                }

                @Override
                public void revoke(String familyGroupId, String guardianId) {}
              });
      viewModel = new MainViewModel(graph.account, groups, graph.session, graph.deviceSession, graph.executors);
    }
  }

  @Test
  public void invitacion_aceptada_cambiaAlGrupoYAvisa() {
    graph.signedIn();
    viewModel.onSessionChanged(true);

    viewModel.acceptInvitation(FakeBackend.INVITATION_TOKEN);

    assertEquals(AppScreen.HOME, state().screen());
    assertEquals(FakeBackend.INVITED_GROUP, graph.session.familyGroupId());
    assertEquals(Integer.valueOf(R.string.invitation_accepted), viewModel.notices().getValue());
    viewModel.noticeShown();
    assertNull(viewModel.notices().getValue());
  }

  @Test
  public void invitacion_vencida_conservaElGrupoYAvisa() {
    graph.signedIn();
    viewModel.onSessionChanged(true);

    viewModel.acceptInvitation("vencida");

    assertEquals(AppScreen.HOME, state().screen());
    assertEquals(FakeBackend.GROUP, graph.session.familyGroupId());
    assertEquals(Integer.valueOf(R.string.error_invitation_expired), viewModel.notices().getValue());
  }

  @Test
  public void modoMenor_conCodigoDelEnlace() {
    viewModel.startChildMode("K7Q2M9");
    assertEquals(AppScreen.CHILD_PAIRING, state().screen());
    assertEquals("K7Q2M9", viewModel.pairingCode());
    viewModel.startChildMode();
    assertNull(viewModel.pairingCode());
  }
}
