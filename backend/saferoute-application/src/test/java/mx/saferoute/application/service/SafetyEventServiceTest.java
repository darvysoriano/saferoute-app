package mx.saferoute.application.service;

import static mx.saferoute.application.service.VigilanceScenario.ARRIVAL_DEADLINE;
import static mx.saferoute.application.service.VigilanceScenario.SCHOOL_LATITUDE;
import static mx.saferoute.application.service.VigilanceScenario.SCHOOL_LONGITUDE;
import static mx.saferoute.application.service.VigilanceScenario.WINDOW_CLOSES;
import static mx.saferoute.application.service.VigilanceScenario.event;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceEventBatchResult;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.port.DeviceEventOutcome;
import mx.saferoute.application.port.DeviceEventRecord;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventRecorded;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class SafetyEventServiceTest {

  private VigilanceScenario scenario;
  private SafetyEventService service;

  @BeforeEach
  void setUp() {
    scenario = new VigilanceScenario();
    service = scenario.service;
  }

  private WatchSession session() {
    return scenario.todaySession();
  }

  private List<SafetyEvent> events(SafetyEventType type) {
    return scenario.fakes.safetyEvents.ofType(type);
  }

  private DeviceEventOutcome outcome(DeviceEventCommand event) {
    return scenario.fakes.deviceEvents.outcomes.get(event.eventId());
  }

  private void arrive() {
    scenario.openWindow();
    scenario.send(scenario.dwellInside());
  }

  private void leave() {
    scenario.at(scenario.now().plus(Duration.ofMinutes(30)));
    scenario.send(scenario.exitOutside());
  }

  private void comeBack() {
    scenario.at(scenario.now().plus(Duration.ofMinutes(20)));
    scenario.send(scenario.dwellInside());
  }

  @Nested
  @Tag("RF-030")
  @Tag("RF-031")
  class Arrival {

    /** RF-030: llegada en ventana con lectura precisa dentro del destino. */
    @Test
    void geofenceDwell_dentroEnVentana_registraLlegadaYPasaAPresent() {
      scenario.openWindow();
      DeviceEventCommand dwell = scenario.dwellInside();

      DeviceEventBatchResult result = scenario.send(dwell);

      assertThat(result.accepted()).containsExactly(dwell.eventId());
      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
      assertThat(session().arrivedAt()).contains(dwell.occurredAt());
      assertThat(events(SafetyEventType.ARRIVAL))
          .singleElement()
          .satisfies(arrival -> {
            assertThat(arrival.watchSessionId()).contains(session().id());
            assertThat(arrival.detectedBy()).contains(DetectedBy.GEOFENCE_DWELL);
            assertThat(arrival.isLocationUnverified()).isFalse();
            assertThat(arrival.dedupKey().value()).isEqualTo("ARRIVAL:" + session().id().value());
          });
      assertThat(outcome(dwell)).isEqualTo(DeviceEventOutcome.PROCESSED);
      assertThat(scenario.fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(SafetyEventRecorded.class);
      assertThat(scenario.fakes.childLock.locked).contains(scenario.sofia.childId());
    }

    /** QA-EVT-01: un segundo DWELL en la sesión no genera otra llegada. */
    @Test
    void geofenceDwell_segundaPermanencia_noDuplicaLaLlegada() {
      arrive();
      DeviceEventCommand second = scenario.dwellInside();

      assertThat(scenario.send(second).accepted()).containsExactly(second.eventId());

      assertThat(events(SafetyEventType.ARRIVAL)).hasSize(1);
      assertThat(outcome(second)).isEqualTo(DeviceEventOutcome.PROCESSED);
    }

    /** RF-037: reenviar el mismo eventId se devuelve como duplicado sin crear filas. */
    @Test
    @Tag("RF-037")
    void registerDeviceEvents_mismoEventId_seDevuelveComoDuplicado() {
      scenario.openWindow();
      DeviceEventCommand dwell = scenario.dwellInside();
      scenario.send(dwell);

      DeviceEventBatchResult retry = scenario.send(dwell);

      assertThat(retry.duplicates()).containsExactly(dwell.eventId());
      assertThat(retry.accepted()).isEmpty();
      assertThat(scenario.fakes.deviceEvents.records).hasSize(1);
      assertThat(events(SafetyEventType.ARRIVAL)).hasSize(1);
    }

    @Test
    void geofenceDwell_antesDeAbrirLaVentana_quedaSoloEnElHistorial() {
      DeviceEventCommand early = scenario.dwellInside();

      scenario.send(early);

      assertThat(outcome(early)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(session().status()).isEqualTo(WatchSessionStatus.SCHEDULED);
      assertThat(scenario.fakes.safetyEvents.byDedupKey).isEmpty();
    }

    /** SDD §8.2, reglas 5 y 6: lectura imprecisa o fuera del círculo no decide. */
    @Test
    void geofenceDwell_lecturaImprecisaOFuera_noRegistraLlegada() {
      scenario.openWindow();
      DeviceEventCommand imprecise =
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              scenario.now(),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              200,
              false);
      DeviceEventCommand outside =
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              scenario.now(),
              SCHOOL_LATITUDE + 0.005,
              SCHOOL_LONGITUDE,
              20,
              false);

      scenario.send(imprecise, outside);

      assertThat(outcome(imprecise)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(outcome(outside)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(session().status()).isEqualTo(WatchSessionStatus.AWAITING);
    }

    /** SDD §8.2, regla 4: la ubicación simulada se registra marcada. */
    @Test
    void geofenceDwell_ubicacionSimulada_registraLaLlegadaSinVerificar() {
      scenario.openWindow();

      scenario.send(
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              scenario.now(),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              true));

      assertThat(events(SafetyEventType.ARRIVAL))
          .singleElement()
          .satisfies(arrival -> assertThat(arrival.isLocationUnverified()).isTrue());
    }

    /** RF-036: un evento diferido se procesa con su hora original. */
    @Test
    @Tag("RF-036")
    void geofenceDwell_eventoDiferido_usaLaHoraOriginal() {
      scenario.openWindow();
      Instant arrivedAt = scenario.now();
      scenario.at(arrivedAt.plus(Duration.ofMinutes(25)));

      scenario.send(
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              arrivedAt,
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              false));

      assertThat(session().arrivedAt()).contains(arrivedAt);
      assertThat(events(SafetyEventType.ARRIVAL).getFirst().occurredAt()).isEqualTo(arrivedAt);
    }

    /** SDD §8.2, regla 2: un reloj adelantado se corrige con la hora de recepción. */
    @Test
    void geofenceDwell_relojAdelantado_usaLaHoraDeRecepcion() {
      scenario.openWindow();
      Instant received = scenario.now();

      scenario.send(
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              received.plus(Duration.ofMinutes(10)),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              false));

      assertThat(session().arrivedAt()).contains(received);
    }

    @Test
    void geofenceDwell_destinoPausadoONoAsignado_seIgnora() {
      scenario.openWindow();
      DestinationView other =
          scenario
              .fakes
              .destinationService()
              .createDestination(
                  scenario.laura.id(),
                  scenario.group.id(),
                  new DestinationCommand(
                      "Casa de Leo",
                      "home",
                      null,
                      SCHOOL_LATITUDE,
                      SCHOOL_LONGITUDE,
                      150,
                      "America/Mexico_City",
                      List.of(scenario.child("Leo").childId().value()),
                      List.of(
                          new ScheduleCommand(
                              "weekly",
                              null,
                              EnumSet.allOf(DayOfWeek.class),
                              LocalTime.of(7, 0),
                              LocalTime.of(14, 0),
                              null,
                              null))))
              .orElseThrow();
      DeviceEventCommand notAssigned =
          event(
              "GEOFENCE_DWELL",
              other.destinationId(),
              scenario.now(),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              false);
      scenario
          .fakes
          .destinationService()
          .changeStatus(scenario.laura.id(), scenario.school.destinationId(), "paused")
          .orElseThrow();
      DeviceEventCommand paused = scenario.dwellInside();

      scenario.send(notAssigned, paused);

      assertThat(outcome(notAssigned)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(outcome(paused)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(scenario.fakes.safetyEvents.byDedupKey).isEmpty();
    }
  }

  @Nested
  @Tag("RF-032")
  class Departure {

    /** RF-032: salida confirmada fuera del radio + 50 m tras la llegada. */
    @Test
    void geofenceExit_fueraTrasLlegar_registraSalidaYPasaAAway() {
      arrive();
      scenario.at(scenario.now().plus(Duration.ofMinutes(30)));
      DeviceEventCommand exit = scenario.exitOutside();

      scenario.send(exit);

      assertThat(session().status()).isEqualTo(WatchSessionStatus.AWAY);
      assertThat(session().lastDepartedAt()).contains(exit.occurredAt());
      assertThat(events(SafetyEventType.DEPARTURE))
          .singleElement()
          .satisfies(departure -> {
            assertThat(departure.detectedBy()).contains(DetectedBy.GEOFENCE_EXIT);
            assertThat(departure.type().isPriorityByDefault()).isTrue();
            assertThat(departure.dedupKey().value()).isEqualTo("DEPARTURE:" + exit.eventId());
          });
    }

    /** Una lectura ambigua (entre el radio y el radio + 50 m) no cuenta como salida. */
    @Test
    void geofenceExit_lecturaAmbigua_noRegistraSalida() {
      arrive();
      DeviceEventCommand ambiguous =
          event(
              "GEOFENCE_EXIT",
              scenario.school.destinationId(),
              scenario.now(),
              SCHOOL_LATITUDE + 0.0016,
              SCHOOL_LONGITUDE,
              20,
              false);

      scenario.send(ambiguous);

      assertThat(outcome(ambiguous)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
    }

    /** WatchSessionStateMachine: sin llegada no hay salida (awaiting → away no existe). */
    @Test
    void geofenceExit_sinLlegadaPrevia_seIgnora() {
      scenario.openWindow();
      DeviceEventCommand exit = scenario.exitOutside();

      scenario.send(exit);

      assertThat(outcome(exit)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(session().status()).isEqualTo(WatchSessionStatus.AWAITING);
      assertThat(events(SafetyEventType.DEPARTURE)).isEmpty();
    }

    @Test
    void geofenceExit_salidaRepetida_noDuplicaLaAlerta() {
      arrive();
      leave();
      DeviceEventCommand again = scenario.exitOutside();

      scenario.send(again);

      assertThat(outcome(again)).isEqualTo(DeviceEventOutcome.PROCESSED);
      assertThat(events(SafetyEventType.DEPARTURE)).hasSize(1);
    }
  }

  @Nested
  @Tag("RF-033")
  class ReEntry {

    /** QA-EVT-03: tras la salida, un DWELL del destino genera RETURN. */
    @Test
    void geofenceDwell_trasLaSalida_registraReingresoYVuelveAPresent() {
      arrive();
      leave();

      comeBack();

      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
      assertThat(events(SafetyEventType.RETURN))
          .singleElement()
          .satisfies(
              reentry -> assertThat(reentry.detectedBy()).contains(DetectedBy.GEOFENCE_DWELL));
      assertThat(events(SafetyEventType.ARRIVAL)).hasSize(1);
    }

    @Test
    void salidasYReingresos_repetidos_registranCadaHechoUnaVez() {
      arrive();
      leave();
      comeBack();
      leave();
      comeBack();

      assertThat(events(SafetyEventType.ARRIVAL)).hasSize(1);
      assertThat(events(SafetyEventType.DEPARTURE)).hasSize(2);
      assertThat(events(SafetyEventType.RETURN)).hasSize(2);
    }
  }

  @Nested
  @Tag("RF-034")
  @Tag("RF-035")
  class NoArrival {

    /** RF-034: sin llegada al vencer el plazo, NO_ARRIVAL y sesión en overdue. */
    @Test
    void handleArrivalDeadline_sinLecturas_emiteNoLlegada() {
      scenario.openWindow();
      scenario.at(ARRIVAL_DEADLINE);

      assertThat(service.handleArrivalDeadline(session().id()).isSuccess()).isTrue();

      assertThat(session().status()).isEqualTo(WatchSessionStatus.OVERDUE);
      assertThat(events(SafetyEventType.NO_ARRIVAL))
          .singleElement()
          .satisfies(noArrival -> {
            assertThat(noArrival.occurredAt()).isEqualTo(ARRIVAL_DEADLINE);
            assertThat(noArrival.location()).isEmpty();
            assertThat(noArrival.detectedBy()).contains(DetectedBy.ARRIVAL_DEADLINE);
            assertThat(noArrival.type().isPriorityByDefault()).isTrue();
          });
    }

    /** QA-EVT-05: la alerta lleva la última ubicación conocida. */
    @Test
    void handleArrivalDeadline_ultimaLecturaFuera_laIncluyeEnLaAlerta() {
      scenario.openWindow();
      scenario.at(ARRIVAL_DEADLINE.minus(Duration.ofMinutes(10)));
      DeviceEventCommand outside =
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              scenario.now(),
              SCHOOL_LATITUDE + 0.01,
              SCHOOL_LONGITUDE,
              15,
              false);
      scenario.send(outside);
      scenario.at(ARRIVAL_DEADLINE);

      service.handleArrivalDeadline(session().id()).orElseThrow();

      assertThat(events(SafetyEventType.NO_ARRIVAL).getFirst().location())
          .hasValueSatisfying(location ->
              assertThat(location.point().latitude()).isEqualTo(SCHOOL_LATITUDE + 0.01));
    }

    /**
     * RF-035, QA-EVT-04: una lectura reciente dentro del destino registra la llegada, no la alerta.
     */
    @Test
    void handleArrivalDeadline_lecturaRecienteDentro_registraLlegadaEnLugarDeAlerta() {
      scenario.openWindow();
      scenario.at(ARRIVAL_DEADLINE.minus(Duration.ofMinutes(2)));
      // Una lectura imprecisa de la geocerca no decidió la llegada, pero sí sirve si es reciente y
      // precisa.
      scenario.fakes.deviceEvents.insertIfAbsent(
          new DeviceEventRecord(
              UUID.randomUUID(),
              scenario.device,
              "PERMISSION_CHANGED",
              null,
              scenario.now(),
              scenario.now(),
              scenario.now(),
              new LocationFix(
                  new GeoPoint(SCHOOL_LATITUDE, SCHOOL_LONGITUDE), 25, scenario.now(), false)));
      scenario.at(ARRIVAL_DEADLINE);

      service.handleArrivalDeadline(session().id()).orElseThrow();

      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
      assertThat(events(SafetyEventType.NO_ARRIVAL)).isEmpty();
      assertThat(events(SafetyEventType.ARRIVAL))
          .singleElement()
          .satisfies(
              arrival -> assertThat(arrival.detectedBy()).contains(DetectedBy.ARRIVAL_DEADLINE));
    }

    @Test
    void handleArrivalDeadline_lecturaDentroPeroAntigua_emiteLaAlerta() {
      scenario.openWindow();
      scenario.fakes.deviceEvents.insertIfAbsent(
          new DeviceEventRecord(
              UUID.randomUUID(),
              scenario.device,
              "BATTERY_LOW",
              null,
              scenario.now(),
              scenario.now(),
              scenario.now(),
              new LocationFix(
                  new GeoPoint(SCHOOL_LATITUDE, SCHOOL_LONGITUDE), 25, scenario.now(), false)));
      scenario.at(ARRIVAL_DEADLINE);

      service.handleArrivalDeadline(session().id()).orElseThrow();

      assertThat(events(SafetyEventType.NO_ARRIVAL)).hasSize(1);
    }

    /** Tarea obsoleta: el menor ya llegó. */
    @Test
    void handleArrivalDeadline_menorPresente_noHaceNada() {
      arrive();
      scenario.at(ARRIVAL_DEADLINE);

      service.handleArrivalDeadline(session().id()).orElseThrow();

      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
      assertThat(events(SafetyEventType.NO_ARRIVAL)).isEmpty();
    }

    @Test
    void handleArrivalDeadline_repetida_emiteUnaSolaAlerta() {
      scenario.openWindow();
      scenario.at(ARRIVAL_DEADLINE);

      service.handleArrivalDeadline(session().id()).orElseThrow();
      service.handleArrivalDeadline(session().id()).orElseThrow();

      assertThat(events(SafetyEventType.NO_ARRIVAL)).hasSize(1);
    }

    /** SDD §8.4: llegada tras la alerta de no llegada, LATE_ARRIVAL con la hora real. */
    @Test
    void geofenceDwell_trasNoLlegada_registraLlegadaTardia() {
      scenario.openWindow();
      scenario.at(ARRIVAL_DEADLINE);
      service.handleArrivalDeadline(session().id()).orElseThrow();
      scenario.at(ARRIVAL_DEADLINE.plus(Duration.ofMinutes(20)));

      scenario.send(scenario.dwellInside());

      assertThat(session().status()).isEqualTo(WatchSessionStatus.PRESENT);
      assertThat(events(SafetyEventType.LATE_ARRIVAL))
          .singleElement()
          .satisfies(late ->
              assertThat(late.dedupKey().value()).isEqualTo("ARRIVAL:" + session().id().value()));
      assertThat(events(SafetyEventType.ARRIVAL)).isEmpty();
    }
  }

  @Nested
  @Tag("RF-036")
  @Tag("RF-037")
  class Batch {

    @Test
    void registerDeviceEvents_dispositivoDesvinculado_respondeDev002() {
      scenario
          .fakes
          .childService()
          .unpairDevice(scenario.laura.id(), scenario.sofia.childId())
          .orElseThrow();

      assertThat(
              service
                  .registerDeviceEvents(scenario.device, List.of(scenario.dwellInside()))
                  .error()
                  .code())
          .isEqualTo("DEV-002");
      assertThat(service.registerDeviceEvents(DeviceId.newId(), List.of()).error().code())
          .isEqualTo("DEV-002");
    }

    @Test
    void registerDeviceEvents_eventosInvalidos_seRechazanSinDetenerElLote() {
      scenario.openWindow();
      var destination = scenario.school.destinationId();
      DeviceEventCommand unknownType =
          event(
              "TELEPORT",
              destination,
              scenario.now(),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              false);
      DeviceEventCommand noLocation =
          new DeviceEventCommand(
              UUID.randomUUID(),
              "GEOFENCE_DWELL",
              destination.value(),
              scenario.now(),
              null,
              null,
              null,
              false);
      DeviceEventCommand noDestination =
          new DeviceEventCommand(
              UUID.randomUUID(),
              "GEOFENCE_EXIT",
              null,
              scenario.now(),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20.0,
              false);
      DeviceEventCommand tooOld =
          event(
              "GEOFENCE_DWELL",
              destination,
              scenario.now().minus(Duration.ofDays(8)),
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              false);
      DeviceEventCommand badLatitude =
          event("GEOFENCE_DWELL", destination, scenario.now(), 95, SCHOOL_LONGITUDE, 20, false);
      DeviceEventCommand partialLocation =
          new DeviceEventCommand(
              UUID.randomUUID(),
              "GEOFENCE_DWELL",
              destination.value(),
              scenario.now(),
              SCHOOL_LATITUDE,
              null,
              20.0,
              false);
      DeviceEventCommand valid = scenario.dwellInside();

      DeviceEventBatchResult result =
          scenario.send(
              unknownType, noLocation, noDestination, tooOld, badLatitude, partialLocation, valid);

      assertThat(result.accepted()).containsExactly(valid.eventId());
      assertThat(result.rejected())
          .extracting(DeviceEventBatchResult.Rejected::eventId)
          .containsExactly(
              unknownType.eventId(),
              noLocation.eventId(),
              noDestination.eventId(),
              tooOld.eventId(),
              badLatitude.eventId(),
              partialLocation.eventId());
      assertThat(result.rejected())
          .allSatisfy(rejected -> assertThat(rejected.code()).isEqualTo("VAL-001"));
      assertThat(events(SafetyEventType.ARRIVAL)).hasSize(1);
    }

    @Test
    void registerDeviceEvents_eventoSinProcesadorTodavia_quedaPendiente() {
      DeviceEventCommand battery =
          new DeviceEventCommand(
              UUID.randomUUID(), "BATTERY_LOW", null, scenario.now(), null, null, null, false);

      assertThat(scenario.send(battery).accepted()).containsExactly(battery.eventId());
      assertThat(outcome(battery)).isEqualTo(DeviceEventOutcome.PENDING);
    }

    @Test
    void registerDeviceEvents_lote_actualizaElUltimoContactoDelDispositivo() {
      scenario.at(scenario.now().plus(Duration.ofMinutes(7)));

      scenario.send();

      assertThat(scenario.fakes.devices.byId.get(scenario.device).lastSeenAt())
          .contains(scenario.now());
    }
  }

  @Nested
  class StateMachine {

    /** WatchSessionStateMachine: una sesión cerrada no admite transiciones. */
    @Test
    void geofenceDwell_sesionCerrada_quedaSoloEnElHistorial() {
      scenario.openWindow();
      Instant inWindow = scenario.now();
      scenario.at(WINDOW_CLOSES.plusSeconds(1));
      scenario.fakes.watchSessionService().closeSession(session().id()).orElseThrow();

      DeviceEventCommand late =
          event(
              "GEOFENCE_DWELL",
              scenario.school.destinationId(),
              inWindow,
              SCHOOL_LATITUDE,
              SCHOOL_LONGITUDE,
              20,
              false);
      scenario.send(late);

      assertThat(session().status()).isEqualTo(WatchSessionStatus.CLOSED);
      assertThat(outcome(late)).isEqualTo(DeviceEventOutcome.IGNORED);
      assertThat(scenario.fakes.safetyEvents.byDedupKey).isEmpty();
    }

    /** Destino pausado: la sesión abierta se cancela y ya no recibe eventos (RF-025). */
    @Test
    @Tag("RF-025")
    void destinoPausado_cancelaLaSesionAbiertaYNoAdmiteLlegadas() {
      scenario.openWindow();

      scenario
          .fakes
          .destinationService()
          .changeStatus(scenario.laura.id(), scenario.school.destinationId(), "paused")
          .orElseThrow();
      service.handleArrivalDeadline(session().id()).orElseThrow();

      assertThat(session().status()).isEqualTo(WatchSessionStatus.CANCELLED);
      assertThat(scenario.fakes.safetyEvents.byDedupKey).isEmpty();
    }
  }

  @Nested
  class DeviceAlerts {

    private void heartbeat(String permission, int battery) {
      scenario
          .fakes
          .deviceService()
          .reportStatus(
              scenario.device, new DeviceStatusCommand(permission, true, true, battery, 0))
          .orElseThrow();
    }

    /** RF-040: reducir el permiso de "todo el tiempo" alerta siempre, con o sin ventana. */
    @Test
    @Tag("RF-040")
    void latido_permisoReducido_registraPermisoRevocadoYNotifica() {
      heartbeat("always", 80);
      scenario.at(scenario.now().plus(Duration.ofMinutes(5)));

      heartbeat("while_in_use", 80);

      assertThat(events(SafetyEventType.PERMISSION_REVOKED))
          .singleElement()
          .satisfies(revoked -> {
            assertThat(revoked.type().isPriorityByDefault()).isTrue();
            assertThat(revoked.watchSessionId()).isEmpty();
          });
      assertThat(scenario.fakes.notifications.byId).hasSize(1);
    }

    /** RF-042: batería bajo el 15 % en ventana activa, una sola vez por ventana. */
    @Test
    @Tag("RF-042")
    void latido_bateriaBajaEnVentana_alertaUnaSolaVez() {
      heartbeat("always", 12);
      assertThat(events(SafetyEventType.BATTERY_LOW)).isEmpty();
      scenario.openWindow();

      heartbeat("always", 12);
      heartbeat("always", 9);

      assertThat(events(SafetyEventType.BATTERY_LOW))
          .singleElement()
          .satisfies(low -> assertThat(low.watchSessionId()).contains(session().id()));
    }

    /**
     * RF-041: sin contacto más de 30 minutos dentro de la ventana, una alerta; al volver,
     * reconexión.
     */
    @Test
    @Tag("RF-041")
    void silencio_masDeTreintaMinutos_alertaUnaVezYReconectaAlVolver() {
      scenario.openWindow();
      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(29)));
      assertThat(service.detectSilentDevices()).isZero();

      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(31)));
      assertThat(service.detectSilentDevices()).isEqualTo(1);
      assertThat(service.detectSilentDevices()).isZero();
      heartbeat("always", 70);

      assertThat(events(SafetyEventType.DEVICE_OFFLINE)).hasSize(1);
      assertThat(events(SafetyEventType.DEVICE_RECONNECTED)).hasSize(1);
      assertThat(session().isOfflineAlerted()).isFalse();
    }

    @Test
    @Tag("RF-041")
    void silencio_eventoDelDispositivo_tambienCuentaComoReconexion() {
      scenario.openWindow();
      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(40)));
      service.detectSilentDevices();

      scenario.send(scenario.dwellInside());

      assertThat(events(SafetyEventType.DEVICE_RECONNECTED)).hasSize(1);
      assertThat(events(SafetyEventType.ARRIVAL)).hasSize(1);
    }

    @Test
    @Tag("RF-041")
    void silencio_conContactoReciente_noAlerta() {
      scenario.openWindow();
      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(25)));
      heartbeat("always", 80);
      scenario.at(VigilanceScenario.WINDOW_OPENS.plus(Duration.ofMinutes(50)));

      assertThat(service.detectSilentDevices()).isZero();
    }
  }
}
