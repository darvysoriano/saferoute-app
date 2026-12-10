package mx.saferoute.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withSubstring;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.work.testing.WorkManagerTestInitHelper;
import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestAppModule;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Modo menor en el dispositivo (Espresso + Hilt): vinculación con el código (RF-015), aviso
 * permanente de uso de la ubicación (RF-018) y asistente de permisos (RF-017).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4.class)
public class ChildModeEspressoTest {

  @Rule public HiltAndroidRule hilt = new HiltAndroidRule(this);

  private FakeBackend backend;
  private ActivityScenario<MainActivity> scenario;

  @Before
  public void setUp() {
    backend = new FakeBackend();
    TestAppModule.backend = backend;
    hilt.inject();
    WorkManagerTestInitHelper.initializeTestWorkManager(ApplicationProvider.getApplicationContext());
  }

  @After
  public void tearDown() {
    if (scenario != null) {
      scenario.close();
    }
  }

  @Test
  public void vinculacion_muestraElAvisoPermanenteYElAsistente() {
    scenario = ActivityScenario.launch(MainActivity.class);
    onView(withId(R.id.child_mode_button)).perform(scrollTo(), click());
    onView(withText(R.string.child_pair_title)).check(matches(isDisplayed()));

    onView(withId(R.id.code_input)).perform(replaceText("12"), closeSoftKeyboard());
    onView(withId(R.id.pair_button)).perform(click());
    onView(withText(R.string.child_pair_code_invalid)).check(matches(isDisplayed()));

    onView(withId(R.id.code_input)).perform(replaceText("k7q2m9"), closeSoftKeyboard());
    onView(withId(R.id.pair_button)).perform(click());

    onView(withText(R.string.child_notice_title)).check(matches(isDisplayed()));
    onView(withId(R.id.notice_text)).check(matches(withSubstring("Sofía")));
    onView(withText(R.string.child_guide_title)).check(matches(isDisplayed()));
    onView(withId(R.id.step_battery_button)).perform(scrollTo()).check(matches(isDisplayed()));
    onView(withId(R.id.send_status_button)).perform(scrollTo(), click());
    onView(withText(R.string.child_status_sent)).check(matches(isDisplayed()));
    assertTrue(backend.calls.contains("pair"));
  }
}
