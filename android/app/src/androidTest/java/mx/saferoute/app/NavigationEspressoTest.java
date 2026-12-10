package mx.saferoute.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.contrib.RecyclerViewActions.actionOnItemAtPosition;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.net.Uri;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import java.time.Instant;
import javax.inject.Inject;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestAppModule;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Navigation Component en el dispositivo: Eventos desde Inicio con su paso al historial, botón
 * Atrás y deep links del correo y de la notificación push.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4.class)
public class NavigationEspressoTest {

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
    androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(
        ApplicationProvider.getApplicationContext());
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

  private void launch(String link) {
    Intent intent =
        link == null
            ? new Intent(ApplicationProvider.getApplicationContext(), MainActivity.class)
            : new Intent(Intent.ACTION_VIEW, Uri.parse(link))
                .setClass(ApplicationProvider.getApplicationContext(), MainActivity.class);
    scenario = ActivityScenario.launch(intent);
  }

  private static String text(int id) {
    return InstrumentationRegistry.getInstrumentation().getTargetContext().getString(id);
  }

  @Test
  public void eventos_desdeInicio_abreElHistorialYAtrasVuelve() {
    signedIn();
    launch(null);
    onView(withId(R.id.inbox_button)).perform(click());
    onView(withText("Eventos (1 sin leer)")).check(matches(isDisplayed()));

    onView(withId(R.id.list)).perform(actionOnItemAtPosition(0, click()));

    onView(withId(R.id.nav_history)).check(matches(isDisplayed()));
    onView(withId(R.id.chip_arrivals)).check(matches(isDisplayed()));
    assertTrue(backend.readNotifications.contains("n-1"));
    pressBack();
    onView(withId(R.id.today_total)).check(matches(isDisplayed()));
  }

  @Test
  public void enlaceDelCorreo_verificaLaCuenta() {
    launch("saferoute://auth/verify-email?token=" + FakeBackend.EMAIL_TOKEN);
    onView(withText(text(R.string.link_email_verified))).check(matches(isDisplayed()));
    onView(withId(R.id.primary_button)).perform(click());
    onView(withId(R.id.email_layout)).check(matches(isDisplayed()));
  }

  @Test
  public void notificacionPush_abreEventosConSesion() {
    signedIn();
    launch("saferoute://events/e-2");
    onView(withText(text(R.string.inbox_title))).check(matches(isDisplayed()));
    assertTrue(backend.readNotifications.contains("n-1"));
  }
}
