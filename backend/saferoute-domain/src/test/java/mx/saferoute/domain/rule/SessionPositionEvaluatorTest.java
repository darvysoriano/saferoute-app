package mx.saferoute.domain.rule;

import static mx.saferoute.domain.TestData.WINDOW_START;
import static mx.saferoute.domain.TestData.fixAt;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import mx.saferoute.domain.TestData;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SessionPositionEvaluatorTest {

  private final VigilanceSettings settings = VigilanceSettings.defaults();
  private final ChildId childId = ChildId.newId();
  private final Instant now = WINDOW_START.plusSeconds(3_600);
  private Destination destination;
  private WatchSession session;

  @BeforeEach
  void setUp() {
    destination = TestData.school(childId);
    session = TestData.openSession(destination, childId);
  }

  private PositionDecision evaluate(double latitudeOffset, double accuracy) {
    return SessionPositionEvaluator.evaluate(
        session, destination, fixAt(latitudeOffset, accuracy, now), now, settings);
  }

  @Test
  void evaluate_esperandoLlegadaYDentro_registraLlegada() {
    assertThat(evaluate(0.0005, 15)).isEqualTo(PositionDecision.REGISTER_ARRIVAL);
  }

  @Test
  void evaluate_precisionInsuficiente_pideOtraLectura() {
    assertThat(evaluate(0.0005, 300)).isEqualTo(PositionDecision.REQUEST_FRESH_LOCATION);
  }

  @Test
  void evaluate_presenteYFueraPorPrimeraVez_sospechaSalida() {
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);

    assertThat(evaluate(0.0040, 15)).isEqualTo(PositionDecision.SUSPECT_DEPARTURE);
  }

  @Test
  void evaluate_presenteFueraTrasTresMinutos_confirmaSalida() {
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);
    session.suspectDeparture(now.minusSeconds(200));

    assertThat(evaluate(0.0040, 15)).isEqualTo(PositionDecision.CONFIRM_DEPARTURE);
  }

  @Test
  void evaluate_presenteYLecturaAmbiguaCercaDelBorde_noCambiaNada() {
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);

    assertThat(evaluate(0.0019, 20)).isEqualTo(PositionDecision.NO_CHANGE);
  }

  @Test
  void evaluate_ausenteYDentro_registraReingreso() {
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);
    session.recordDeparture(WINDOW_START.plusSeconds(1_800), DetectedBy.GEOFENCE_EXIT, null);

    assertThat(evaluate(0.0005, 15)).isEqualTo(PositionDecision.REGISTER_RETURN);
  }

  @Test
  void isReusable_lecturaDeTresMinutosYPrecisa_esReutilizable() {
    assertThat(
            SessionPositionEvaluator.isReusable(fixAt(0, 20, now.minusSeconds(180)), now, settings))
        .isTrue();
    assertThat(
            SessionPositionEvaluator.isReusable(fixAt(0, 20, now.minusSeconds(360)), now, settings))
        .isFalse();
  }
}
