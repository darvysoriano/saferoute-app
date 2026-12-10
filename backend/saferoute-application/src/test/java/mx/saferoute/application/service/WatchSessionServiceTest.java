package mx.saferoute.application.service;

import static mx.saferoute.application.service.VigilanceScenario.ARRIVAL_DEADLINE;
import static mx.saferoute.application.service.VigilanceScenario.WINDOW_CLOSES;
import static mx.saferoute.application.service.VigilanceScenario.WINDOW_OPENS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.service.FamilyServiceFakes.ScheduledTask;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionCancelled;
import mx.saferoute.domain.model.session.WatchSessionOpened;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("RF-024")
@Tag("RF-028")
class WatchSessionServiceTest {

  private VigilanceScenario scenario;
  private WatchSessionService service;

  @BeforeEach
  void setUp() {
    scenario = new VigilanceScenario();
    service = scenario.fakes.watchSessionService();
  }

  private List<WatchSession> sessions() {
    return List.copyOf(scenario.fakes.watchSessions.byId.values());
  }

  private List<ScheduledTask> tasksOf(WatchSession session) {
    return scenario.fakes.sessionTasks.scheduled.stream()
        .filter(task -> task.watchSessionId().equals(session.id()))
        .toList();
  }

  /** SDD §4.6: sesiones de las próximas 36 horas en la zona del destino. */
  @Test
  void materializacion_alCrearElDestino_creaLasVentanasDeLas36HorasConSusTareas() {
    assertThat(sessions())
        .extracting(session -> session.window().sessionDate())
        .containsExactlyInAnyOrder(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 10));
    WatchSession today = scenario.todaySession();
    assertThat(today.status()).isEqualTo(WatchSessionStatus.SCHEDULED);
    assertThat(today.window().startsAt()).isEqualTo(WINDOW_OPENS);
    assertThat(today.window().endsAt()).isEqualTo(WINDOW_CLOSES);
    assertThat(tasksOf(today))
        .containsExactly(
            new ScheduledTask("window-opened", today.id(), WINDOW_OPENS),
            new ScheduledTask("arrival-deadline", today.id(), ARRIVAL_DEADLINE),
            new ScheduledTask("window-closed", today.id(), WINDOW_CLOSES));
  }

  @Test
  void materializeUpcoming_repetida_noDuplicaSesiones() {
    assertThat(service.materializeUpcoming()).isZero();

    scenario.at(Instant.parse("2026-11-10T12:30:00Z"));
    assertThat(service.materializeUpcoming()).isEqualTo(1);
    assertThat(sessions()).hasSize(3);
  }

  @Test
  void materializacion_ventanaYaAbierta_seAbreDeInmediatoYSinPlazoVencido() {
    scenario.at(Instant.parse("2026-11-09T15:00:00Z"));
    var home = scenario.destination("Casa");

    WatchSession today = scenario.session(home.destinationId(), LocalDate.of(2026, 11, 9));
    assertThat(tasksOf(today))
        .extracting(ScheduledTask::name, ScheduledTask::at)
        .containsExactly(
            tuple("window-opened", scenario.now()), tuple("window-closed", WINDOW_CLOSES));
  }

  @Test
  void openSession_yCloseSession_recorrenLaMaquinaDeEstados() {
    WatchSession today = scenario.todaySession();
    scenario.at(WINDOW_OPENS);

    service.openSession(today.id()).orElseThrow();
    assertThat(scenario.todaySession().status()).isEqualTo(WatchSessionStatus.AWAITING);
    service.openSession(today.id()).orElseThrow();
    scenario.at(WINDOW_CLOSES);
    service.closeSession(today.id()).orElseThrow();

    assertThat(scenario.todaySession().status()).isEqualTo(WatchSessionStatus.CLOSED);
    assertThat(scenario.fakes.account.publisher.published)
        .filteredOn(WatchSessionOpened.class::isInstance)
        .hasSize(1);
  }

  @Test
  void tareas_deUnaSesionBorrada_noTienenEfecto() {
    WatchSession today = scenario.todaySession();
    scenario
        .fakes
        .destinationService()
        .removeDestination(scenario.laura.id(), scenario.school.destinationId())
        .orElseThrow();

    assertThat(service.openSession(today.id()).isSuccess()).isTrue();
    assertThat(scenario.fakes.watchSessions.byId).doesNotContainKey(today.id());
  }

  /** RF-025, QA-CYC-04: pausar cancela la sesión abierta y borra las que no se abrieron. */
  @Test
  @Tag("RF-025")
  void pausa_cancelaLaAbiertaYBorraLasProgramadas_yReanudarLasRecrea() {
    scenario.openWindow();
    WatchSession open = scenario.todaySession();

    scenario
        .fakes
        .destinationService()
        .changeStatus(scenario.laura.id(), scenario.school.destinationId(), "paused")
        .orElseThrow();

    assertThat(open.status()).isEqualTo(WatchSessionStatus.CANCELLED);
    assertThat(sessions()).containsExactly(open);
    assertThat(scenario.fakes.account.publisher.published)
        .hasAtLeastOneElementOfType(WatchSessionCancelled.class);

    scenario
        .fakes
        .destinationService()
        .changeStatus(scenario.laura.id(), scenario.school.destinationId(), "active")
        .orElseThrow();

    assertThat(sessions())
        .extracting(session -> session.window().sessionDate(), WatchSession::status)
        .containsExactlyInAnyOrder(
            tuple(LocalDate.of(2026, 11, 9), WatchSessionStatus.CANCELLED),
            tuple(LocalDate.of(2026, 11, 10), WatchSessionStatus.SCHEDULED));
  }

  /**
   * QA-CYC-05: editar conserva la sesión en curso y rematerializa las futuras con el horario nuevo.
   */
  @Test
  @Tag("RF-025")
  void edicion_conservaLaSesionEnCursoYRehaceLasFuturas() {
    scenario.openWindow();
    WatchSession inProgress = scenario.todaySession();

    scenario
        .fakes
        .destinationService()
        .replaceDestination(
            scenario.laura.id(),
            scenario.school.destinationId(),
            new DestinationCommand(
                "Escuela",
                "school",
                null,
                VigilanceScenario.SCHOOL_LATITUDE,
                VigilanceScenario.SCHOOL_LONGITUDE,
                300,
                "America/Mexico_City",
                List.of(scenario.sofia.childId().value()),
                List.of(
                    new ScheduleCommand(
                        "weekly",
                        null,
                        EnumSet.allOf(DayOfWeek.class),
                        LocalTime.of(8, 0),
                        LocalTime.of(15, 0),
                        null,
                        null))))
        .orElseThrow();

    assertThat(inProgress.status()).isEqualTo(WatchSessionStatus.AWAITING);
    WatchSession tomorrow =
        scenario.session(scenario.school.destinationId(), LocalDate.of(2026, 11, 10));
    assertThat(tomorrow.window().startsAt()).isEqualTo(Instant.parse("2026-11-10T14:00:00Z"));
    assertThat(sessions()).hasSize(2);
  }

  @Test
  void materializacion_variosMenores_unaSesionPorMenorYVentana() {
    var leo = scenario.child("Leo");
    scenario
        .fakes
        .destinationService()
        .createDestination(
            scenario.laura.id(),
            scenario.group.id(),
            new DestinationCommand(
                "Natación",
                "sports",
                null,
                19.4,
                -99.1,
                150,
                "America/Mexico_City",
                List.of(scenario.sofia.childId().value(), leo.childId().value()),
                List.of(
                    new ScheduleCommand(
                        "once",
                        LocalDate.of(2026, 11, 10),
                        null,
                        LocalTime.of(17, 0),
                        LocalTime.of(18, 0),
                        null,
                        null))))
        .orElseThrow();

    assertThat(
            sessions().stream()
                .filter(
                    session -> session.window().sessionDate().equals(LocalDate.of(2026, 11, 10)))
                .filter(session ->
                    session.window().startsAt().equals(Instant.parse("2026-11-10T23:00:00Z"))))
        .extracting(WatchSession::childId)
        .containsExactlyInAnyOrder(scenario.sofia.childId(), leo.childId());
    assertThat(Duration.between(scenario.now(), Instant.parse("2026-11-10T23:00:00Z")))
        .isLessThan(WatchSessionService.HORIZON);
  }
}
