package mx.saferoute.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.contrib.RecyclerViewActions.actionOnItemAtPosition;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertTrue;

import android.view.View;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.google.android.material.textfield.TextInputLayout;
import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import java.time.Instant;
import javax.inject.Inject;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestAppModule;
import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Pruebas de interfaz en el dispositivo (Espresso + Hilt) del modo tutor contra el servidor
 * simulado: registro, inicio de sesión, recuperación, consentimiento, grupo, menores, destinos,
 * panel, historial y ajustes (QA-E2E-UI, docs/qa).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4.class)
public class TutorFlowEspressoTest {

  @Rule public HiltAndroidRule hilt = new HiltAndroidRule(this);

  /** Inicio pide POST_NOTIFICATIONS (Android 13+); el diálogo del sistema taparía la app. */
  @Rule
  public androidx.test.rule.GrantPermissionRule notifications =
      androidx.test.rule.GrantPermissionRule.grant(android.Manifest.permission.POST_NOTIFICATIONS);

  @Inject SessionManager session;

  private FakeBackend backend;
  private ActivityScenario<MainActivity> scenario;

  @Before
  public void setUp() {
    backend = new FakeBackend();
    TestAppModule.backend = backend;
    hilt.inject();
  }

  @After
  public void tearDown() {
    if (scenario != null) {
      scenario.close();
    }
  }

  private void signedIn() {
    session.start(
        new Session(
            FakeBackend.GUARDIAN, "Laura", "laura@example.com", "access-1",
            Instant.parse("2026-11-14T18:15:00Z"), "refresh-1", FakeBackend.GROUP));
  }

  private void launch() {
    scenario = ActivityScenario.launch(MainActivity.class);
  }

  /** Escribe en el EditText de un TextInputLayout (el campo interno no tiene id propio). */
  private static void type(int layoutId, String text) {
    onView(withId(layoutId)).perform(scrollTo(), setText(text));
  }

  private static ViewAction setText(String text) {
    return new ViewAction() {
      @Override
      public Matcher<View> getConstraints() {
        return isDisplayed();
      }

      @Override
      public String getDescription() {
        return "escribir «" + text + "»";
      }

      @Override
      public void perform(UiController controller, View view) {
        ((TextInputLayout) view).getEditText().setText(text);
        controller.loopMainThreadUntilIdle();
      }
    };
  }

  private static void tab(int itemId) {
    onView(withId(itemId)).perform(click());
  }

  /** Pulsa una vista hija dentro del renglón indicado de una lista. */
  private static ViewAction clickChild(int id) {
    return new ViewAction() {
      @Override
      public Matcher<View> getConstraints() {
        return isDisplayed();
      }

      @Override
      public String getDescription() {
        return "pulsar la vista " + id + " del renglón";
      }

      @Override
      public void perform(UiController controller, View view) {
        view.findViewById(id).performClick();
        controller.loopMainThreadUntilIdle();
      }
    };
  }

  // -------------------------------------------------------------------------------------------

  @Test
  public void registro_avisoYConsentimiento_llegaAInicio() {
    backend.pendingConsents.add(Profile.CHILD_LOCATION);
    launch();
    onView(withId(R.id.switch_mode_button)).perform(click());
    type(R.id.name_layout, "Ana");
    type(R.id.email_layout, "ana@example.com");
    type(R.id.password_layout, "corta");
    onView(withId(R.id.primary_button)).perform(scrollTo(), click());
    onView(withText(R.string.field_password_rule)).check(matches(isDisplayed()));

    type(R.id.password_layout, "Escuela2026");
    onView(withId(R.id.notice_check)).perform(scrollTo(), click());
    onView(withId(R.id.primary_button)).perform(scrollTo(), click());

    onView(withText(R.string.consent_title)).check(matches(isDisplayed()));
    onView(withId(R.id.accept_button)).perform(scrollTo(), click());
    onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()));
    onView(withId(R.id.today_total)).check(matches(withText("Hoy: 3 eventos")));
  }

  @Test
  public void inicioDeSesion_erroresYEntrada() {
    launch();
    type(R.id.email_layout, "laura@example.com");
    type(R.id.password_layout, "otra");
    onView(withId(R.id.primary_button)).perform(click());
    onView(withText(R.string.error_credentials)).check(matches(isDisplayed()));

    type(R.id.password_layout, "Escuela2026");
    onView(withId(R.id.primary_button)).perform(click());
    onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()));
  }

  @Test
  public void recuperacionDeContrasena_muestraElAviso() {
    launch();
    type(R.id.email_layout, "laura@example.com");
    onView(withId(R.id.forgot_button)).perform(click());
    onView(withText(R.string.auth_reset_sent)).check(matches(isDisplayed()));
    assertTrue(backend.calls.contains("forgot"));
  }

  @Test
  public void variosGrupos_seEligeUno() {
    backend.groups.add(FakeBackend.group("fg-2", "Abuelos", "member"));
    signedIn();
    session.selectGroup(null);
    launch();
    onView(withText(R.string.family_pick_group)).check(matches(isDisplayed()));
    onView(withText("Abuelos")).perform(click());
    onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()));
  }

  @Test
  public void panelEHistorial() {
    signedIn();
    launch();
    onView(withId(R.id.today_total)).check(matches(withText("Hoy: 3 eventos")));
    onView(withId(R.id.period_month)).perform(scrollTo(), click());
    assertTrue(backend.calls.contains("statistics:month"));
    tab(R.id.nav_history);
    onView(withText(R.string.event_arrival)).check(matches(isDisplayed()));
  }

  @Test
  public void menores_altaYCodigoDeVinculacion() {
    signedIn();
    launch();
    tab(R.id.nav_children);
    onView(withText("Sofía")).check(matches(isDisplayed()));

    onView(withId(R.id.add_button)).perform(click());
    onView(withId(R.id.name_input)).inRoot(isDialog()).perform(replaceText("Leo"));
    onView(withId(R.id.year_input)).inRoot(isDialog()).perform(replaceText("2018"), closeSoftKeyboard());
    onView(withText(R.string.action_save)).inRoot(isDialog()).perform(click());
    onView(withText("Leo")).check(matches(isDisplayed()));

    onView(withId(R.id.list)).perform(actionOnItemAtPosition(0, clickChild(R.id.row_primary)));
    onView(withId(R.id.pairing_code)).inRoot(isDialog()).check(matches(withText("K7Q2M9")));
    onView(withText(R.string.action_close)).inRoot(isDialog()).perform(click());
  }

  @Test
  public void destinos_altaPorCoordenadasYPausa() {
    signedIn();
    launch();
    tab(R.id.nav_destinations);
    onView(withText("Escuela")).check(matches(isDisplayed()));
    onView(withId(R.id.list)).perform(actionOnItemAtPosition(0, clickChild(R.id.row_primary)));
    assertTrue(backend.calls.contains("status:paused"));

    onView(withId(R.id.add_button)).perform(click());
    type(R.id.name_layout, "Casa");
    type(R.id.latitude_layout, "19.4");
    type(R.id.longitude_layout, "-99.1");
    onView(allOf(withText("Sofía"), isDescendantOfA(withId(R.id.children_group)))).perform(scrollTo(), click());
    onView(withId(R.id.save_button)).perform(scrollTo(), click());
    assertTrue(backend.calls.contains("createDestination"));
    onView(allOf(withId(R.id.title), withText(R.string.destinations_title))).check(matches(isDisplayed()));
  }

  @Test
  public void ajustes_preferenciasGrupoYCierreDeSesion() {
    signedIn();
    launch();
    tab(R.id.nav_settings);
    onView(withId(R.id.profile_email)).check(matches(withText("laura@example.com")));
    onView(withId(R.id.preference_list))
        .perform(actionOnItemAtPosition(0, clickChild(R.id.enabled_switch)));
    assertTrue(backend.calls.contains("updatePreferences"));

    onView(withId(R.id.family_button)).perform(scrollTo(), click());
    onView(withText("Jorge")).check(matches(isDisplayed()));
    onView(withId(R.id.list)).perform(actionOnItemAtPosition(1, clickChild(R.id.row_secondary)));
    assertTrue(backend.calls.contains("revoke:g-jorge"));
    androidx.test.espresso.Espresso.pressBack();

    onView(withId(R.id.sign_out_button)).perform(scrollTo(), click());
    onView(withText(R.string.auth_login_title)).check(matches(isDisplayed()));
  }
}
