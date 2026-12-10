package mx.saferoute.domain.rule;

import static mx.saferoute.domain.TestData.MEXICO_CITY;
import static mx.saferoute.domain.TestData.weekdaySchedule;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import mx.saferoute.domain.model.destination.DestinationSchedule;
import mx.saferoute.domain.model.session.SessionWindow;
import org.junit.jupiter.api.Test;

class ScheduleWindowTest {

  @Test
  void occurrence_horarioSemanalEnCiudadDeMexico_convierteLaVentanaAUtc() {
    SessionWindow window =
        ScheduleWindow.occurrence(weekdaySchedule(), MEXICO_CITY, LocalDate.of(2026, 11, 9))
            .orElseThrow();

    assertThat(window.startsAt()).isEqualTo(Instant.parse("2026-11-09T13:00:00Z"));
    assertThat(window.endsAt()).isEqualTo(Instant.parse("2026-11-09T20:00:00Z"));
    assertThat(window.arrivalDeadlineAt()).isEqualTo(Instant.parse("2026-11-09T13:45:00Z"));
  }

  @Test
  void occurrence_diaNoIncluidoEnLaRecurrencia_noGeneraVentana() {
    assertThat(
            ScheduleWindow.occurrence(weekdaySchedule(), MEXICO_CITY, LocalDate.of(2026, 11, 14)))
        .isEmpty();
  }

  @Test
  void occurrence_cambioDeHorarioDeVeranoEnTijuana_conservaLaHoraLocal() {
    ZoneId tijuana = ZoneId.of("America/Tijuana");
    DestinationSchedule schedule = weekdaySchedule();

    SessionWindow beforeChange =
        ScheduleWindow.occurrence(schedule, tijuana, LocalDate.of(2026, 3, 6)).orElseThrow();
    SessionWindow afterChange =
        ScheduleWindow.occurrence(schedule, tijuana, LocalDate.of(2026, 3, 9)).orElseThrow();

    assertThat(beforeChange.startsAt()).isEqualTo(Instant.parse("2026-03-06T15:00:00Z"));
    assertThat(afterChange.startsAt()).isEqualTo(Instant.parse("2026-03-09T14:00:00Z"));
  }

  @Test
  void occurrencesStartingBetween_treintaYSeisHoras_devuelveLasVentanasEnOrden() {
    List<SessionWindow> windows =
        ScheduleWindow.occurrencesStartingBetween(
            weekdaySchedule(),
            MEXICO_CITY,
            Instant.parse("2026-11-09T12:00:00Z"),
            Instant.parse("2026-11-11T00:00:00Z"));

    assertThat(windows)
        .extracting(SessionWindow::sessionDate)
        .containsExactly(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 10));
  }
}
