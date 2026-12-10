package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import mx.saferoute.application.dto.DeviceLocationCommand;
import mx.saferoute.application.dto.VerificationOutcome;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Ciclo de verificación cada 20 minutos (RF-044, SDD §9.3). */
@Tag("RF-044")
class VerificationServiceTest {

  private VigilanceScenario scenario;
  private VerificationService service;
  private FamilyServiceFakes fakes;

  @BeforeEach
  void setUp() {
    scenario = new VigilanceScenario();
    fakes = scenario.fakes;
    service = fakes.verificationService();
    Device device = fakes.devices.byId.get(scenario.device);
    device.updatePushToken("token-sofia");
    fakes.devices.save(device);
    scenario.openWindow();
  }

  private WatchSession session() {
    return scenario.todaySession();
  }

  private DeviceLocationCommand reading(UUID requestId, double latitude) {
    return new DeviceLocationCommand(
        requestId, latitude, VigilanceScenario.SCHOOL_LONGITUDE, 20.0, scenario.now(), false);
  }

  private UUID requestCycle(int cycle) {
    scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(20L * cycle)));
    assertThat(service.handleVerificationDue(session().id(), cycle))
        .isEqualTo(VerificationOutcome.LOCATION_REQUESTED);
    return fakes.verificationTasks.last().requestId();
  }

  private boolean recorded(SafetyEventType type) {
    return fakes.safetyEvents.byDedupKey.values().stream().anyMatch(event -> event.type() == type);
  }

  @Test
  void scheduleFirstCycle_programaElCicloUnoALos20Minutos() {
    service.scheduleFirstCycle(session().id());
    var first = fakes.verificationTasks.last();
    assertThat(first.name()).isEqualTo("verification-due");
    assertThat(first.cycle()).isEqualTo(1);
    assertThat(first.at()).isEqualTo(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(20)));
  }

  @Nested
  class SinLecturaReciente {

    @Test
    void handleVerificationDue_pideUbicacionPorFcmYProgramaElVencimiento() {
      UUID requestId = requestCycle(1);

      var push = fakes.pushSender.sent.getLast();
      assertThat(push.token()).isEqualTo("token-sofia");
      assertThat(push.isHighPriority()).isTrue();
      assertThat(push.data())
          .containsEntry("kind", "LOCATION_REQUEST")
          .containsEntry("locationRequestId", requestId.toString())
          .hasSize(2);
      assertThat(fakes.verificationTasks.last().name()).isEqualTo("verification-timeout");
      assertThat(fakes.verificationTasks.last().at())
          .isEqualTo(scenario.now().plus(Duration.ofMinutes(5)));
    }

    @Test
    void respuestaDentro_registraLlegadaPorVerificacionYProgramaElSiguienteCiclo() {
      UUID requestId = requestCycle(1);

      assertThat(
              service
                  .recordDeviceLocation(
                      scenario.device, reading(requestId, VigilanceScenario.SCHOOL_LATITUDE))
                  .isSuccess())
          .isTrue();

      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
      assertThat(recorded(SafetyEventType.ARRIVAL)).isTrue();
      assertThat(session().verificationCycle()).isEqualTo(1);
      assertThat(fakes.verificationTasks.last().cycle()).isEqualTo(2);
      assertThat(fakes.locationRequests.status.get(requestId)).isEqualTo("fulfilled");
      assertThat(fakes.locationSamples.sources).containsExactly("verification");
      assertThat(service.handleVerificationTimeout(session().id(), 1, requestId))
          .isEqualTo(VerificationOutcome.ANSWERED);
    }

    @Test
    void sinRespuestaReciente_reintentaALos10Minutos() {
      UUID requestId = requestCycle(1);
      fakes.devices.byId.get(scenario.device).markSeen(scenario.now().minus(Duration.ofMinutes(5)));
      scenario.at(scenario.now().plus(Duration.ofMinutes(5)));

      assertThat(service.handleVerificationTimeout(session().id(), 1, requestId))
          .isEqualTo(VerificationOutcome.RETRY_LATER);

      assertThat(fakes.locationRequests.status.get(requestId)).isEqualTo("timed_out");
      var retry = fakes.verificationTasks.last();
      assertThat(retry.cycle()).isEqualTo(2);
      assertThat(retry.at()).isEqualTo(scenario.now().plus(Duration.ofMinutes(10)));
    }

    @Test
    void sinRespuestaYMasDe30MinutosSinContacto_alertaUnaVez() {
      UUID first = requestCycle(1);
      scenario.at(scenario.now().plus(Duration.ofMinutes(5)));
      service.handleVerificationTimeout(session().id(), 1, first);
      UUID second = requestCycle(2);
      scenario.at(scenario.now().plus(Duration.ofMinutes(5)));

      assertThat(service.handleVerificationTimeout(session().id(), 2, second))
          .isEqualTo(VerificationOutcome.OFFLINE_ALERTED);
      assertThat(recorded(SafetyEventType.DEVICE_OFFLINE)).isTrue();
    }

    @Test
    void respuestaTardia_seGuardaPeroNoCierraElCiclo() {
      UUID requestId = requestCycle(1);
      scenario.at(scenario.now().plus(Duration.ofMinutes(6)));
      service.handleVerificationTimeout(session().id(), 1, requestId);

      service.recordDeviceLocation(
          scenario.device, reading(requestId, VigilanceScenario.SCHOOL_LATITUDE + 0.005));

      assertThat(fakes.locationSamples.sources).containsExactly("event");
      assertThat(session().status()).isEqualTo(WatchSessionStatus.AWAITING);
    }
  }

  @Nested
  class LecturaReutilizable {

    @Test
    void handleVerificationDue_conLecturaReciente_noDespiertaAlDispositivo() {
      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(18)));
      service.recordDeviceLocation(
          scenario.device, reading(null, VigilanceScenario.SCHOOL_LATITUDE));
      int pushes = fakes.pushSender.sent.size();
      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(20)));

      assertThat(service.handleVerificationDue(session().id(), 1))
          .isEqualTo(VerificationOutcome.REUSED_READING);

      assertThat(fakes.pushSender.sent).hasSize(pushes);
      assertThat(session().verificationCycle()).isEqualTo(1);
      assertThat(fakes.verificationTasks.last().cycle()).isEqualTo(2);
    }

    @Test
    void cicloQueNoEsElVigente_esObsoleto() {
      assertThat(service.handleVerificationDue(session().id(), 3))
          .isEqualTo(VerificationOutcome.OBSOLETE);
    }
  }

  @Nested
  class SalidaNoReportada {

    @Test
    void lecturaFuera_sospechaYConfirmaALos3Minutos() {
      scenario.send(scenario.dwellInside());
      UUID requestId = requestCycle(1);
      service.recordDeviceLocation(
          scenario.device, reading(requestId, VigilanceScenario.SCHOOL_LATITUDE + 0.005));
      assertThat(session().pendingDepartureSince()).isPresent();
      assertThat(fakes.verificationTasks.scheduled)
          .extracting(FamilyServiceFakes.RecordingVerificationTasks.Scheduled::name)
          .contains("departure-confirmation");

      scenario.at(scenario.now().plus(Duration.ofMinutes(3)));
      assertThat(service.handleDepartureConfirmation(session().id()))
          .isEqualTo(VerificationOutcome.LOCATION_REQUESTED);
      UUID confirmation =
          UUID.fromString(fakes.pushSender.sent.getLast().data().get("locationRequestId"));
      service.recordDeviceLocation(
          scenario.device, reading(confirmation, VigilanceScenario.SCHOOL_LATITUDE + 0.005));

      assertThat(session().status()).isEqualTo(WatchSessionStatus.AWAY);
      assertThat(recorded(SafetyEventType.DEPARTURE)).isTrue();
    }

    @Test
    void lecturaDentroTrasLaSospecha_cancelaLaSalida() {
      scenario.send(scenario.dwellInside());
      UUID requestId = requestCycle(1);
      service.recordDeviceLocation(
          scenario.device, reading(requestId, VigilanceScenario.SCHOOL_LATITUDE + 0.005));
      scenario.at(scenario.now().plus(Duration.ofMinutes(1)));
      service.recordDeviceLocation(
          scenario.device, reading(null, VigilanceScenario.SCHOOL_LATITUDE));
      scenario.at(scenario.now().plus(Duration.ofMinutes(2)));

      assertThat(service.handleDepartureConfirmation(session().id()))
          .isEqualTo(VerificationOutcome.OBSOLETE);
      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
    }
  }

  @Test
  void recordDeviceLocation_lecturaInvalidaODispositivoDesvinculado_falla() {
    var future =
        new DeviceLocationCommand(
            null, 19.0, -99.0, 10.0, scenario.now().plus(Duration.ofHours(1)), false);
    assertThat(service.recordDeviceLocation(scenario.device, future).error().code())
        .isEqualTo("VAL-001");
    var incomplete = new DeviceLocationCommand(null, null, -99.0, 10.0, scenario.now(), false);
    assertThat(service.recordDeviceLocation(scenario.device, incomplete).error().code())
        .isEqualTo("VAL-001");
    var badPoint = new DeviceLocationCommand(null, 120.0, -99.0, 10.0, scenario.now(), false);
    assertThat(service.recordDeviceLocation(scenario.device, badPoint).isFailure()).isTrue();
    var ok = reading(null, VigilanceScenario.SCHOOL_LATITUDE);
    assertThat(
            service
                .recordDeviceLocation(
                    new mx.saferoute.domain.model.device.DeviceId(UUID.randomUUID()), ok)
                .error()
                .code())
        .isEqualTo("DEV-002");
  }

  @Test
  void sinTokenDelDispositivo_cuentaComoCicloFallido() {
    Device device = fakes.devices.byId.get(scenario.device);
    device.updatePushToken(null);
    fakes.devices.save(device);
    device.markSeen(scenario.now());
    scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(20)));

    assertThat(service.handleVerificationDue(session().id(), 1))
        .isEqualTo(VerificationOutcome.NO_DEVICE);
    assertThat(service.handleDepartureConfirmation(session().id()))
        .isEqualTo(VerificationOutcome.OBSOLETE);
  }
}
