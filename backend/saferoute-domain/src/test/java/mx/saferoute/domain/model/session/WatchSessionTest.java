package mx.saferoute.domain.model.session;

import static mx.saferoute.domain.TestData.ARRIVAL_DEADLINE;
import static mx.saferoute.domain.TestData.WINDOW_END;
import static mx.saferoute.domain.TestData.WINDOW_START;
import static mx.saferoute.domain.TestData.fixAt;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import mx.saferoute.domain.TestData;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WatchSessionTest {

  private final VigilanceSettings settings = VigilanceSettings.defaults();
  private final ChildId childId = ChildId.newId();
  private WatchSession session;

  @BeforeEach
  void setUp() {
    Destination destination = TestData.school(childId);
    session = TestData.openSession(destination, childId);
  }

  @Test
  void open_sesionProgramada_pasaAAwaitingYEmiteEvento() {
    Destination destination = TestData.school(childId);
    WatchSession scheduled =
        WatchSession.schedule(
            destination.activeSchedules().getFirst().id(),
            destination.id(),
            childId,
            TestData.mondayWindow());

    scheduled.open(WINDOW_START);

    assertThat(scheduled.status()).isEqualTo(WatchSessionStatus.AWAITING);
    assertThat(scheduled.pullDomainEvents()).singleElement().isInstanceOf(WatchSessionOpened.class);
  }

  @Test
  void recordArrival_dentroDeLaVentana_pasaAPresenteYEmiteLlegada() {
    Instant arrivalAt = WINDOW_START.plusSeconds(1_200);

    session.recordArrival(arrivalAt, DetectedBy.GEOFENCE_DWELL, fixAt(0.0005, 10, arrivalAt));

    assertThat(session.status()).isEqualTo(WatchSessionStatus.PRESENT);
    assertThat(session.arrivedAt()).contains(arrivalAt);
    assertThat(session.pullDomainEvents())
        .singleElement()
        .isInstanceOfSatisfying(
            ArrivalRecorded.class, event -> assertThat(event.isLate()).isFalse());
  }

  @Test
  void recordArrival_segundaLlegada_noEmiteOtroEvento() {
    Instant arrivalAt = WINDOW_START.plusSeconds(1_200);
    session.recordArrival(arrivalAt, DetectedBy.GEOFENCE_DWELL, null);
    session.pullDomainEvents();

    session.recordArrival(arrivalAt.plusSeconds(60), DetectedBy.VERIFICATION, null);

    assertThat(session.pullDomainEvents()).isEmpty();
  }

  @Test
  void recordArrival_fueraDeLaVentana_devuelveSes002SinCambiarEstado() {
    assertThat(
            session
                .recordArrival(WINDOW_END.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null)
                .error()
                .code())
        .isEqualTo("SES-002");
    assertThat(session.status()).isEqualTo(WatchSessionStatus.AWAITING);
  }

  @Test
  void recordArrival_despuesDeLaAlertaDeNoLlegada_esLlegadaTardia() {
    session.markArrivalOverdue(ARRIVAL_DEADLINE, null);
    session.pullDomainEvents();

    session.recordArrival(ARRIVAL_DEADLINE.plusSeconds(300), DetectedBy.GEOFENCE_DWELL, null);

    assertThat(session.pullDomainEvents())
        .singleElement()
        .isInstanceOfSatisfying(
            ArrivalRecorded.class, event -> assertThat(event.isLate()).isTrue());
  }

  @Test
  void markArrivalOverdue_conLlegadaRegistrada_noTieneEfecto() {
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);
    session.pullDomainEvents();

    session.markArrivalOverdue(ARRIVAL_DEADLINE, null);

    assertThat(session.status()).isEqualTo(WatchSessionStatus.PRESENT);
    assertThat(session.pullDomainEvents()).isEmpty();
  }

  @Test
  void recordDeparture_trasLaLlegada_pasaAAusenteYLuegoReingresa() {
    Instant arrivalAt = WINDOW_START.plusSeconds(60);
    session.recordArrival(arrivalAt, DetectedBy.GEOFENCE_DWELL, null);

    session.recordDeparture(arrivalAt.plusSeconds(7_200), DetectedBy.GEOFENCE_EXIT, null);
    session.recordArrival(arrivalAt.plusSeconds(8_000), DetectedBy.GEOFENCE_DWELL, null);

    assertThat(session.status()).isEqualTo(WatchSessionStatus.PRESENT);
    assertThat(session.pullDomainEvents())
        .extracting(DomainEvent::getClass)
        .containsExactly(ArrivalRecorded.class, DepartureRecorded.class, ReturnRecorded.class);
  }

  @Test
  void isDepartureConfirmable_salidaSospechada_exigeTresMinutos() {
    Instant now = WINDOW_START.plusSeconds(3_600);
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);
    session.suspectDeparture(now);

    assertThat(session.isDepartureConfirmable(now.plusSeconds(170), settings)).isFalse();
    assertThat(session.isDepartureConfirmable(now.plusSeconds(180), settings)).isTrue();
  }

  @Test
  void cancel_sesionConElMenorPresente_quedaCancelada() {
    session.recordArrival(WINDOW_START.plusSeconds(60), DetectedBy.GEOFENCE_DWELL, null);
    session.pullDomainEvents();

    session.cancel(WINDOW_START.plusSeconds(3_600));

    assertThat(session.status()).isEqualTo(WatchSessionStatus.CANCELLED);
    assertThat(session.pullDomainEvents())
        .singleElement()
        .isInstanceOf(WatchSessionCancelled.class);
    assertThat(session.nextVerificationDueAt(settings)).isEmpty();
  }

  @Test
  void verificationDueAt_ciclosPlanificados_noAcumulanRetrasos() {
    assertThat(session.verificationDueAt(1, settings))
        .isEqualTo(WINDOW_START.plus(Duration.ofMinutes(20)));
    session.completeVerificationCycle(1, WINDOW_START.plus(Duration.ofMinutes(24)));

    assertThat(session.nextVerificationDueAt(settings))
        .contains(WINDOW_START.plus(Duration.ofMinutes(40)));
    assertThat(session.isCurrentVerificationCycle(1)).isFalse();
  }

  @Test
  void nextVerificationDueAt_ultimoCicloDeLaVentana_noProgramaMas() {
    for (int cycle = 1; cycle <= 21; cycle++) {
      session.completeVerificationCycle(cycle, session.verificationDueAt(cycle, settings));
    }

    assertThat(session.nextVerificationDueAt(settings)).isEmpty();
  }

  @Test
  void failVerificationCycle_sinContactoMasDeTreintaMinutos_alertaUnaSolaVez() {
    Instant now = WINDOW_START.plus(Duration.ofMinutes(60));
    Instant lastSeen = now.minus(Duration.ofMinutes(31));

    VerificationFailureOutcome first = session.failVerificationCycle(1, now, lastSeen, settings);
    VerificationFailureOutcome second =
        session.failVerificationCycle(2, now.plusSeconds(600), lastSeen, settings);

    assertThat(first).isEqualTo(VerificationFailureOutcome.OFFLINE_ALERTED);
    assertThat(second).isEqualTo(VerificationFailureOutcome.ALREADY_ALERTED);
    assertThat(session.pullDomainEvents())
        .singleElement()
        .isInstanceOf(DeviceOfflineDetected.class);
  }

  @Test
  void failVerificationCycle_contactoReciente_reintentaSinAlertar() {
    Instant now = WINDOW_START.plus(Duration.ofMinutes(20));

    assertThat(session.failVerificationCycle(1, now, now.minus(Duration.ofMinutes(25)), settings))
        .isEqualTo(VerificationFailureOutcome.RETRY_LATER);
    assertThat(session.pullDomainEvents()).isEmpty();
  }

  @Test
  void recordDeviceReconnected_trasAlertaDeSinConexion_emiteReconexion() {
    Instant now = WINDOW_START.plus(Duration.ofMinutes(60));
    session.failVerificationCycle(1, now, null, settings);
    session.pullDomainEvents();

    session.recordDeviceReconnected(now.plusSeconds(60));

    assertThat(session.isOfflineAlerted()).isFalse();
    assertThat(session.pullDomainEvents()).singleElement().isInstanceOf(DeviceReconnected.class);
  }

  /** RF-041: sin contacto más de 30 minutos dentro de la ventana, una sola alerta por sesión. */
  @Test
  void detectDeviceSilence_masDeTreintaMinutosSinContacto_alertaUnaSolaVez() {
    session.pullDomainEvents();
    Instant lastSeen = WINDOW_START.plusSeconds(600);
    Instant now = lastSeen.plusSeconds(31 * 60);

    assertThat(session.detectDeviceSilence(now, lastSeen, settings)).isTrue();
    assertThat(session.detectDeviceSilence(now.plusSeconds(600), lastSeen, settings)).isFalse();

    assertThat(session.isOfflineAlerted()).isTrue();
    assertThat(session.pullDomainEvents())
        .singleElement()
        .isInstanceOf(DeviceOfflineDetected.class);
  }

  @Test
  void detectDeviceSilence_contactoAnteriorALaVentana_cuentaDesdeLaApertura() {
    Instant lastSeenBefore = WINDOW_START.minusSeconds(3_600);

    assertThat(
            session.detectDeviceSilence(
                WINDOW_START.plusSeconds(29 * 60), lastSeenBefore, settings))
        .isFalse();
    assertThat(session.detectDeviceSilence(WINDOW_START.plusSeconds(31 * 60), null, settings))
        .isTrue();
  }

  @Test
  void detectDeviceSilence_sesionCerrada_noAlerta() {
    session.close(WINDOW_END);

    assertThat(session.detectDeviceSilence(WINDOW_END.plusSeconds(3_600), null, settings))
        .isFalse();
  }
}
