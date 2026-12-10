package mx.saferoute.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Dialog;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;
import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import dagger.hilt.android.testing.HiltTestApplication;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import javax.inject.Inject;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.feature.auth.ui.AuthFragment;
import mx.saferoute.app.feature.auth.ui.ConsentFragment;
import mx.saferoute.app.feature.children.ui.ChildrenFragment;
import mx.saferoute.app.feature.dashboard.ui.DashboardFragment;
import mx.saferoute.app.feature.destinations.ui.DestinationEditorFragment;
import mx.saferoute.app.feature.destinations.ui.DestinationsFragment;
import mx.saferoute.app.feature.events.ui.HistoryFragment;
import mx.saferoute.app.feature.family.ui.FamilyFragment;
import mx.saferoute.app.feature.family.ui.GroupPickerFragment;
import mx.saferoute.app.feature.settings.ui.SettingsFragment;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.MainLooper;
import mx.saferoute.app.testing.TestAppModule;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * Recorrido del modo tutor en la app real (Robolectric + Hilt) contra el servidor simulado: inicio
 * de sesión, registro, consentimiento, selector de grupo y cada pestaña con sus acciones.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner.class)
@Config(application = HiltTestApplication.class)
public class MainActivityTest {

  @Rule public HiltAndroidRule hilt = new HiltAndroidRule(this);

  @Inject SessionManager session;
  @Inject mx.saferoute.app.feature.childmode.data.DeviceSessionStore deviceSession;

  private FakeBackend backend;
  private ActivityScenario<MainActivity> scenario;
  private MainActivity activity;

  @Before
  public void setUp() {
    backend = new FakeBackend();
    TestAppModule.backend = backend;
    hilt.inject();
    androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(
        androidx.test.core.app.ApplicationProvider.getApplicationContext());
  }

  @After
  public void tearDown() {
    if (scenario != null) {
      scenario.close();
    }
  }

  private void signIn() {
    session.start(
        new Session(
            FakeBackend.GUARDIAN, "Laura", "laura@example.com", "access-1",
            Instant.parse("2026-11-14T18:15:00Z"), "refresh-1", FakeBackend.GROUP));
  }

  private void launch() {
    launch(null);
  }

  /** Abre la app con un deep link {@code saferoute://…} como lo haría el sistema, o sin él. */
  private void launch(String link) {
    scenario =
        link == null
            ? ActivityScenario.launch(MainActivity.class)
            : ActivityScenario.launch(
                new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))
                    .setClass(androidx.test.core.app.ApplicationProvider.getApplicationContext(), MainActivity.class));
    AtomicReference<MainActivity> ref = new AtomicReference<>();
    scenario.onActivity(ref::set);
    activity = ref.get();
    MainLooper.idle();
  }

  private Fragment current() {
    MainLooper.idle();
    // NavHostFragment: el destino visible es su fragmento de navegación principal.
    Fragment host = activity.getSupportFragmentManager().findFragmentById(R.id.fragment_container);
    return host.getChildFragmentManager().getPrimaryNavigationFragment();
  }

  private <T extends View> T view(int id) {
    MainLooper.idle();
    // Primero en el destino visible: el NavHostFragment puede conservar un momento la vista del
    // destino que sale, con los mismos ids.
    Fragment shown = current();
    T found = shown != null && shown.getView() != null ? shown.getView().findViewById(id) : null;
    if (found == null) {
      found = activity.findViewById(id);
    }
    assertNotNull("vista " + activity.getResources().getResourceEntryName(id), found);
    return found;
  }

  private void type(int layoutId, String text) {
    TextInputLayout layout = view(layoutId);
    EditText edit = layout.getEditText();
    edit.setText(text);
  }

  private void click(int id) {
    view(id).performClick();
    MainLooper.idle();
  }

  private void tab(int itemId) {
    BottomNavigationView navigation = view(R.id.bottom_navigation);
    navigation.setSelectedItemId(itemId);
    MainLooper.idle();
  }

  private RecyclerView.ViewHolder row(int recyclerId, int position) {
    RecyclerView list = view(recyclerId);
    list.measure(
        View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
    list.layout(0, 0, 1080, 1920);
    RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(position);
    assertNotNull("renglón " + position, holder);
    return holder;
  }

  private static void clickInRow(RecyclerView.ViewHolder holder, int id) {
    holder.itemView.findViewById(id).performClick();
    MainLooper.idle();
  }

  private static AlertDialog dialog() {
    MainLooper.idle();
    Dialog latest = ShadowDialog.getLatestDialog();
    assertNotNull(latest);
    return (AlertDialog) latest;
  }

  private static String text(View view, int id) {
    return ((TextView) view.findViewById(id)).getText().toString();
  }

  // ------------------------------------------------------------------------------------------

  @Test
  public void inicioDeSesion_valida_yEntraAInicio() {
    launch();
    assertTrue(current() instanceof AuthFragment);

    click(R.id.primary_button);
    assertNotNull(((TextInputLayout) view(R.id.email_layout)).getError());

    type(R.id.email_layout, "laura@example.com");
    type(R.id.password_layout, "otra");
    click(R.id.primary_button);
    assertEquals(activity.getString(R.string.error_credentials), ((TextView) view(R.id.message)).getText().toString());

    type(R.id.password_layout, "Escuela2026");
    click(R.id.primary_button);

    assertTrue(current() instanceof DashboardFragment);
    assertEquals(View.VISIBLE, view(R.id.bottom_navigation).getVisibility());
  }

  @Test
  public void registro_exigeAceptarElAviso_yRecuperacion() {
    launch();
    click(R.id.switch_mode_button);
    assertEquals(View.VISIBLE, view(R.id.name_layout).getVisibility());
    type(R.id.name_layout, "Ana");
    type(R.id.email_layout, "ana@example.com");
    type(R.id.password_layout, "Escuela2026");
    click(R.id.primary_button);
    assertNotNull(((CompoundButton) view(R.id.notice_check)).getError());

    click(R.id.notice_link);
    Intent opened = shadowOf(activity).getNextStartedActivity();
    assertEquals("https://example.com/aviso", opened.getDataString());
    ((CompoundButton) view(R.id.notice_check)).setChecked(true);
    click(R.id.primary_button);
    assertTrue(current() instanceof DashboardFragment);
  }

  @Test
  public void recuperacionDeContrasena_avisaDelEnvio() {
    launch();
    type(R.id.email_layout, "laura@example.com");
    click(R.id.forgot_button);
    assertEquals(activity.getString(R.string.auth_reset_sent), ((TextView) view(R.id.message)).getText().toString());
    click(R.id.switch_mode_button);
    click(R.id.switch_mode_button);
    assertEquals(View.VISIBLE, view(R.id.forgot_button).getVisibility());
  }

  @Test
  public void consentimientoPendiente_bloqueaHastaAceptar() {
    backend.pendingConsents.add(Profile.CHILD_LOCATION);
    signIn();
    launch();
    assertTrue(current() instanceof ConsentFragment);
    click(R.id.notice_link);
    assertNotNull(shadowOf(activity).getNextStartedActivity());

    click(R.id.accept_button);

    assertTrue(current() instanceof DashboardFragment);
  }

  @Test
  public void consentimiento_cerrarSesion_vuelveAlInicioDeSesion() {
    backend.pendingConsents.add(Profile.CHILD_LOCATION);
    signIn();
    launch();
    backend.failure = FakeBackend.http(500, null);
    click(R.id.accept_button);
    assertEquals(View.VISIBLE, view(R.id.message).getVisibility());
    backend.failure = null;
    click(R.id.sign_out_button);
    assertTrue(current() instanceof AuthFragment);
  }

  @Test
  public void variosGrupos_seEligeEnElSelector() {
    backend.groups.add(FakeBackend.group("fg-2", "Abuelos", "member"));
    signIn();
    session.selectGroup(null);
    launch();
    assertTrue(current() instanceof GroupPickerFragment);

    row(R.id.list, 1).itemView.performClick();

    assertTrue(current() instanceof DashboardFragment);
    assertEquals("fg-2", session.familyGroupId());
  }

  @Test
  public void sinRedNiGrupo_muestraReintentar() {
    signIn();
    session.selectGroup(null);
    backend.failure = new java.io.IOException("sin red");
    launch();
    assertEquals(View.VISIBLE, view(R.id.error_group).getVisibility());
    backend.failure = null;
    click(R.id.retry_button);
    assertTrue(current() instanceof DashboardFragment);
  }

  @Test
  public void pestanas_inicioEHistorial() {
    signIn();
    launch();
    assertTrue(current() instanceof DashboardFragment);
    click(R.id.period_week);
    assertTrue(backend.calls.contains("statistics:week"));
    click(R.id.period_month);
    click(R.id.refresh_button);
    clickInRow(row(R.id.child_list, 0), R.id.child_name);
    row(R.id.child_list, 0).itemView.performClick();
    MainLooper.idle();
    assertTrue(current() instanceof HistoryFragment);

    tab(R.id.nav_dashboard);
    tab(R.id.nav_history);
    assertTrue(current() instanceof HistoryFragment);
    assertTrue(backend.calls.contains("history"));
  }

  @Test
  public void pestanaMenores_codigoEdicionYBorrado() {
    signIn();
    launch();
    tab(R.id.nav_children);
    assertTrue(current() instanceof ChildrenFragment);
    RecyclerView.ViewHolder sofia = row(R.id.list, 0);
    assertEquals("Sofía", text(sofia.itemView, R.id.row_title));

    clickInRow(sofia, R.id.row_primary);
    AlertDialog pairing = dialog();
    assertEquals("K7Q2M9", ((TextView) pairing.findViewById(R.id.pairing_code)).getText().toString());
    pairing.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();

    click(R.id.add_button);
    AlertDialog editor = dialog();
    ((EditText) editor.findViewById(R.id.name_input)).setText("");
    editor.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    assertNotNull(((TextInputLayout) editor.findViewById(R.id.name_layout)).getError());
    ((EditText) editor.findViewById(R.id.name_input)).setText("Leo");
    ((EditText) editor.findViewById(R.id.year_input)).setText("2018");
    editor.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();
    assertTrue(backend.calls.contains("createChild"));

    row(R.id.list, 0).itemView.performClick();
    AlertDialog edit = dialog();
    edit.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
    AlertDialog confirm = dialog();
    confirm.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();
    assertTrue(backend.calls.contains("deleteChild"));
  }

  @Test
  public void pestanaDestinos_pausaEdicionYBorrado() {
    signIn();
    launch();
    tab(R.id.nav_destinations);
    assertTrue(current() instanceof DestinationsFragment);
    RecyclerView.ViewHolder school = row(R.id.list, 0);
    assertTrue(text(school.itemView, R.id.row_subtitle).contains("07:00–14:00"));

    clickInRow(school, R.id.row_primary);
    assertTrue(backend.calls.contains("status:paused"));

    row(R.id.list, 0).itemView.performClick();
    MainLooper.idle();
    assertTrue(current() instanceof DestinationEditorFragment);
    type(R.id.name_layout, "Escuela primaria");
    click(R.id.save_button);
    assertTrue(backend.calls.contains("updateDestination"));
    assertTrue(current() instanceof DestinationsFragment);

    click(R.id.add_button);
    assertTrue(current() instanceof DestinationEditorFragment);
    click(R.id.save_button);
    assertNotNull(((TextInputLayout) view(R.id.latitude_layout)).getError());
    assertEquals(View.VISIBLE, view(R.id.children_error).getVisibility());
    type(R.id.name_layout, "Casa");
    type(R.id.latitude_layout, "19.4");
    type(R.id.longitude_layout, "-99.1");
    ChipGroup children = view(R.id.children_group);
    ((Chip) children.getChildAt(0)).setChecked(true);
    click(R.id.save_button);
    assertTrue(backend.calls.contains("createDestination"));

    click(R.id.add_button);
    click(R.id.cancel_button);
    assertTrue(current() instanceof DestinationsFragment);

    clickInRow(row(R.id.list, 0), R.id.row_secondary);
    dialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();
    assertTrue(backend.calls.contains("deleteDestination"));
  }

  @Test
  public void pestanaAjustes_preferenciasPerfilFamiliaYSesion() {
    backend.isEmailVerified = false;
    signIn();
    launch();
    tab(R.id.nav_settings);
    assertTrue(current() instanceof SettingsFragment);
    assertEquals("Laura", ((TextView) view(R.id.profile_name)).getText().toString());
    assertEquals(View.VISIBLE, view(R.id.verify_button).getVisibility());
    click(R.id.verify_button);
    assertTrue(backend.calls.contains("resend"));

    RecyclerView.ViewHolder arrival = row(R.id.preference_list, 0);
    ((CompoundButton) arrival.itemView.findViewById(R.id.enabled_switch)).setChecked(false);
    MainLooper.idle();
    assertTrue(backend.calls.contains("updatePreferences"));
    ((CompoundButton) row(R.id.preference_list, 1).itemView.findViewById(R.id.priority_switch)).setChecked(false);
    MainLooper.idle();

    click(R.id.rename_button);
    AlertDialog rename = dialog();
    rename.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();
    assertTrue(backend.calls.contains("rename"));

    click(R.id.family_button);
    assertTrue(current() instanceof FamilyFragment);
    RecyclerView.ViewHolder jorge = row(R.id.list, 1);
    clickInRow(jorge, R.id.row_secondary);
    assertTrue(backend.calls.contains("revoke:g-jorge"));
    click(R.id.add_button);
    Intent share = shadowOf(activity).getNextStartedActivity();
    assertEquals(Intent.ACTION_CHOOSER, share.getAction());
    activity.back();
    MainLooper.idle();
    assertTrue(current() instanceof SettingsFragment);

    click(R.id.sign_out_button);
    assertTrue(current() instanceof AuthFragment);
  }

  @Test
  public void ajustes_eliminarCuentaYCambiarGrupo() {
    backend.groups.add(FakeBackend.group("fg-2", "Abuelos", "member"));
    signIn();
    launch();
    tab(R.id.nav_settings);
    click(R.id.switch_group_button);
    assertTrue(current() instanceof GroupPickerFragment);
    row(R.id.list, 0).itemView.performClick();
    assertTrue(current() instanceof DashboardFragment);

    tab(R.id.nav_settings);
    click(R.id.delete_button);
    AlertDialog delete = dialog();
    delete.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();
    assertEquals(activity.getString(R.string.field_required), ((TextView) view(R.id.message)).getText().toString());
    activity.getOnBackPressedDispatcher().onBackPressed();
    MainLooper.idle();
  }

  // ------------------------------------------------------------------------------ modo menor

  @Test
  public void modoMenor_vinculacionAvisoPermanenteYAsistenteDePermisos() {
    launch();
    click(R.id.child_mode_button);
    assertTrue(current() instanceof mx.saferoute.app.feature.childmode.ui.ChildPairingFragment);

    ((EditText) view(R.id.code_input)).setText("123");
    click(R.id.pair_button);
    assertNotNull(((TextInputLayout) view(R.id.code_layout)).getError());
    ((EditText) view(R.id.code_input)).setText("AAAAAA");
    click(R.id.pair_button);
    assertEquals(activity.getString(R.string.error_pairing_code), ((TextView) view(R.id.message)).getText().toString());

    click(R.id.back_button);
    assertTrue(current() instanceof AuthFragment);
    click(R.id.child_mode_button);
    ((EditText) view(R.id.code_input)).setText("k7q2m9");
    click(R.id.pair_button);

    assertTrue(current() instanceof mx.saferoute.app.feature.childmode.ui.ChildHomeFragment);
    assertTrue(((TextView) view(R.id.notice_text)).getText().toString().contains("Sofía"));
    assertEquals(View.VISIBLE, view(R.id.step_location_button).getVisibility());
    assertTrue(view(R.id.step_location_button).isEnabled());
    assertTrue(backend.calls.contains("pair"));
    android.app.NotificationManager manager = activity.getSystemService(android.app.NotificationManager.class);
    assertNotNull(shadowOf(manager).getNotification(mx.saferoute.app.feature.childmode.data.ChildStatusNotifier.NOTIFICATION_ID));

    click(R.id.step_location_button);
    shadowOf(activity.getApplication())
        .grantPermissions(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            android.Manifest.permission.POST_NOTIFICATIONS);
    scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED);
    scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
    MainLooper.idle();
    assertEquals(View.GONE, view(R.id.step_location_button).getVisibility());
    assertEquals(View.GONE, view(R.id.step_background_button).getVisibility());
    assertEquals(View.VISIBLE, view(R.id.step_battery_button).getVisibility());
    assertEquals(activity.getString(R.string.child_progress, 3), ((TextView) view(R.id.progress_text)).getText().toString());

    click(R.id.step_battery_button);
    click(R.id.send_status_button);
    assertEquals(activity.getString(R.string.child_status_sent), ((TextView) view(R.id.message)).getText().toString());
  }

  @Test
  public void modoMenor_yaVinculado_abreDirectoElAvisoYLosPasos() {
    deviceSession.save(new mx.saferoute.app.feature.childmode.data.DeviceSession("dev-1", FakeBackend.CHILD, "Sofía", "a", "r", 1));
    launch();
    assertTrue(current() instanceof mx.saferoute.app.feature.childmode.ui.ChildHomeFragment);
    click(R.id.step_location_button);
    assertEquals(activity.getString(R.string.child_never_sent), ((TextView) view(R.id.last_heartbeat)).getText().toString());
    assertEquals(
        mx.saferoute.app.R.string.child_hint_background,
        mx.saferoute.app.feature.childmode.ui.ChildHomeFragmentAccess.hint(
            mx.saferoute.app.feature.childmode.data.PermissionGuide.Step.BACKGROUND_LOCATION));
    deviceSession.clear();
    MainLooper.idle();
    assertTrue(current() instanceof AuthFragment);
  }

  // ---------------------------------------------- navegación, deep links y servicios conectados

  @Test
  public void enlaceDeVerificacion_seAplicaAunSinSesion() {
    launch("saferoute://auth/verify-email?token=" + FakeBackend.EMAIL_TOKEN);
    assertTrue(current() instanceof mx.saferoute.app.feature.auth.ui.AccountLinkFragment);
    assertEquals(activity.getString(R.string.link_email_verified), ((TextView) view(R.id.message)).getText().toString());
    assertTrue(backend.calls.contains("verifyEmail:" + FakeBackend.EMAIL_TOKEN));

    click(R.id.primary_button);
    assertTrue(current() instanceof AuthFragment);
  }

  @Test
  public void enlaceDeNuevaContrasena_validaYGuarda() {
    launch("saferoute://auth/reset-password?token=" + FakeBackend.EMAIL_TOKEN);
    assertTrue(current() instanceof mx.saferoute.app.feature.auth.ui.AccountLinkFragment);
    type(R.id.password_layout, "corta");
    click(R.id.primary_button);
    assertNotNull(((TextInputLayout) view(R.id.password_layout)).getError());
    type(R.id.password_layout, "Nueva2026");
    click(R.id.primary_button);
    assertEquals(activity.getString(R.string.link_password_changed), ((TextView) view(R.id.message)).getText().toString());
    assertTrue(backend.calls.contains("resetPassword:" + FakeBackend.EMAIL_TOKEN));
  }

  @Test
  public void notificacion_abreEventosYMarcaLeido_soloConSesion() {
    launch("saferoute://events/e-2");
    assertTrue(current() instanceof AuthFragment); // Espera al inicio de sesión.
    assertTrue(backend.readNotifications.isEmpty());

    type(R.id.email_layout, "laura@example.com");
    type(R.id.password_layout, "Escuela2026");
    click(R.id.primary_button);

    assertTrue(current() instanceof mx.saferoute.app.feature.inbox.ui.InboxFragment);
    assertEquals(java.util.List.of("n-1"), backend.readNotifications);
    activity.getOnBackPressedDispatcher().onBackPressed();
    MainLooper.idle();
    assertTrue(current() instanceof DashboardFragment);
  }

  @Test
  public void eventos_desdeInicio_paginaYAbreElHistorialDelMenor() {
    signIn();
    launch();
    click(R.id.inbox_button);
    assertTrue(current() instanceof mx.saferoute.app.feature.inbox.ui.InboxFragment);
    assertEquals(
        activity.getResources().getQuantityString(R.plurals.inbox_title_unread, 1, 1),
        ((TextView) view(R.id.title)).getText().toString());
    click(R.id.secondary_button);
    assertTrue(backend.calls.contains("inbox:c-2"));

    row(R.id.list, 0).itemView.performClick();
    MainLooper.idle();
    assertTrue(current() instanceof HistoryFragment);
    assertEquals(FakeBackend.CHILD, current().getArguments().getString(HistoryFragment.ARG_CHILD_ID));
    assertTrue(backend.readNotifications.contains("n-1"));
    assertEquals(R.id.nav_history, ((BottomNavigationView) view(R.id.bottom_navigation)).getSelectedItemId());
  }

  @Test
  public void invitacion_porEnlace_seAceptaYCambiaDeGrupo() {
    signIn();
    launch("saferoute://invitations/accept?token=" + FakeBackend.INVITATION_TOKEN);
    assertTrue(backend.calls.contains("accept:" + FakeBackend.INVITATION_TOKEN));
    assertEquals(FakeBackend.INVITED_GROUP, session.familyGroupId());
    assertTrue(current() instanceof DashboardFragment);
  }

  @Test
  public void qrDeVinculacion_conLaCamara_prellenaElCodigo() {
    launch("saferoute://pair?code=K7Q2M9");
    assertTrue(current() instanceof mx.saferoute.app.feature.childmode.ui.ChildPairingFragment);
    assertEquals("K7Q2M9", ((EditText) view(R.id.code_input)).getText().toString());
  }

  @Test
  public void google_iniciaSesion_yCuentaNuevaPideElAviso() {
    backend.isGoogleAccountNew = true;
    launch();
    assertEquals(View.VISIBLE, view(R.id.google_button).getVisibility());
    click(R.id.google_button);
    assertEquals(activity.getString(R.string.auth_google_needs_notice), ((TextView) view(R.id.message)).getText().toString());
    assertEquals(View.VISIBLE, view(R.id.notice_check).getVisibility()); // Pasó a registro.

    ((CompoundButton) view(R.id.notice_check)).setChecked(true);
    click(R.id.google_button);
    assertTrue(current() instanceof DashboardFragment);
  }

  @Test
  public void grupoFamiliar_elTutorPrincipalCambiaElNombre() {
    signIn();
    launch();
    tab(R.id.nav_settings);
    click(R.id.family_button);
    assertTrue(current() instanceof FamilyFragment);
    assertEquals("Grupo familiar: Familia Martínez", ((TextView) view(R.id.title)).getText().toString());

    click(R.id.title);
    AlertDialog dialog = dialog();
    EditText input = findEditText(dialog.getWindow().getDecorView());
    input.setText("Familia Soto");
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    MainLooper.idle();
    assertTrue(backend.calls.contains("renameGroup:Familia Soto"));
    assertEquals("Grupo familiar: Familia Soto", ((TextView) view(R.id.title)).getText().toString());
  }

  @Test
  public void enlacesDesconocidos_seIgnoran() {
    launch("saferoute://auth/otra-accion?token=x");
    assertTrue(current() instanceof AuthFragment);
    scenario.close();
    launch("saferoute://desconocido/algo");
    assertTrue(current() instanceof AuthFragment);
    scenario.close();
    launch("https://example.com/events/e-1");
    assertTrue(current() instanceof AuthFragment);
    assertTrue(backend.calls.stream().noneMatch(call -> call.startsWith("verifyEmail")));
  }

  @Test
  public void inicio_pideElPermisoDeNotificacionesUnaSolaVez() {
    signIn();
    launch();
    assertTrue(current() instanceof DashboardFragment);
    var request = shadowOf(activity).getLastRequestedPermission();
    assertNotNull(request);
    assertEquals(android.Manifest.permission.POST_NOTIFICATIONS, request.requestedPermissions[0]);
    tab(R.id.nav_settings);
    tab(R.id.nav_dashboard);
    assertTrue(request == shadowOf(activity).getLastRequestedPermission()); // Sin otra solicitud.
  }

  @Test
  public void inicio_conPermisoConcedido_noLoVuelveAPedir() {
    shadowOf((android.app.Application) androidx.test.core.app.ApplicationProvider.getApplicationContext())
        .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
    signIn();
    launch();
    assertEquals(null, shadowOf(activity).getLastRequestedPermission());
  }

  private static EditText findEditText(View root) {
    if (root instanceof EditText edit) {
      return edit;
    }
    if (root instanceof android.view.ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        EditText found = findEditText(group.getChildAt(i));
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
