package mx.saferoute.application.service;

import static mx.saferoute.application.service.VigilanceScenario.ARRIVAL_DEADLINE;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.DashboardView;
import mx.saferoute.application.dto.DashboardView.ChildCard;
import mx.saferoute.application.dto.DashboardView.ChildStatus;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.dto.StatisticsBucket;
import mx.saferoute.application.dto.StatisticsView;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.model.event.DedupKey;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.Guardian;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Panel del grupo (RF-043, RF-055). El reloj está en el lunes 2026-11-09 a las 12:00 UTC. */
class DashboardServiceTest {

  private VigilanceScenario scenario;
  private DashboardService service;

  @BeforeEach
  void setUp() {
    scenario = new VigilanceScenario();
    service = scenario.fakes.dashboardService();
  }

  private DashboardView dashboard(String zone) {
    return service.dashboard(scenario.laura.id(), scenario.group.id(), zone).orElseThrow();
  }

  private ChildCard sofiaCard() {
    return dashboard("America/Mexico_City").children().stream()
        .filter(card -> card.childId().equals(scenario.sofia.childId()))
        .findFirst()
        .orElseThrow();
  }

  private void event(SafetyEventType type, Instant at) {
    scenario.fakes.safetyEvents.insertIfAbsent(
        SafetyEvent.record(
            type,
            scenario.sofia.childId(),
            null,
            scenario.school.destinationId(),
            at,
            null,
            DetectedBy.GEOFENCE_DWELL,
            new DedupKey(type + ":" + UUID.randomUUID())));
  }

  @Nested
  @Tag("RF-043")
  class ChildCards {

    @Test
    void tarjeta_sinVentanaAbierta_muestraLaProximaVentanaYElDispositivo() {
      ChildCard card = sofiaCard();

      assertThat(card.displayName()).isEqualTo("Sofía");
      assertThat(card.status()).isEqualTo(ChildStatus.NO_WINDOW);
      assertThat(card.nextDestinationId()).isEqualTo(scenario.school.destinationId());
      assertThat(card.nextWindowStartsAt()).isEqualTo(VigilanceScenario.WINDOW_OPENS);
      assertThat(card.device()).isNotNull();
      assertThat(card.device().locationPermission()).isEqualTo("denied");
      assertThat(card.device().pairingStatus()).isEqualTo("incomplete");
    }

    /** RF-043: permisos, última conexión y batería del dispositivo vinculado. */
    @Test
    void tarjeta_trasUnLatido_muestraPermisosBateriaYUltimaConexion() {
      scenario
          .fakes
          .deviceService()
          .reportStatus(scenario.device, new DeviceStatusCommand("always", true, true, 64, 0))
          .orElseThrow();

      DashboardView.DeviceStatus device = sofiaCard().device();

      assertThat(device.locationPermission()).isEqualTo("always");
      assertThat(device.pairingStatus()).isEqualTo("complete");
      assertThat(device.batteryLevel()).isEqualTo(64);
      assertThat(device.lastSeenAt()).isEqualTo(scenario.now());
    }

    @Test
    void tarjeta_segunLaSesion_reflejaEnCaminoEnDestinoFueraYNoLlegada() {
      scenario.openWindow();
      assertThat(sofiaCard().status()).isEqualTo(ChildStatus.ON_THE_WAY);
      assertThat(sofiaCard().currentDestinationId()).isEqualTo(scenario.school.destinationId());

      scenario.send(scenario.dwellInside());
      assertThat(sofiaCard().status()).isEqualTo(ChildStatus.AT_DESTINATION);

      scenario.at(scenario.now().plus(Duration.ofMinutes(30)));
      scenario.send(scenario.exitOutside());
      assertThat(sofiaCard().status()).isEqualTo(ChildStatus.AWAY);
    }

    @Test
    void tarjeta_noLlegadaYSinConexion_tienenPrioridad() {
      scenario.openWindow();
      scenario.at(ARRIVAL_DEADLINE);
      scenario.service.handleArrivalDeadline(scenario.todaySession().id()).orElseThrow();
      assertThat(sofiaCard().status()).isEqualTo(ChildStatus.OVERDUE);

      scenario.at(ARRIVAL_DEADLINE.plus(Duration.ofMinutes(40)));
      scenario.service.detectSilentDevices();

      assertThat(sofiaCard().status()).isEqualTo(ChildStatus.OFFLINE);
    }

    @Test
    void tarjeta_menorSinDispositivo_noTieneEstadoDeDispositivo() {
      ChildView leo = scenario.child("Leo");

      ChildCard card =
          dashboard("UTC").children().stream()
              .filter(c -> c.childId().equals(leo.childId()))
              .findFirst()
              .orElseThrow();

      assertThat(card.device()).isNull();
      assertThat(card.nextWindowStartsAt()).isNull();
    }
  }

  @Nested
  @Tag("RF-055")
  class Today {

    /** Eventos de hoy en la zona del tutor: llegadas, salidas, no llegadas y reingresos. */
    @Test
    void eventosDeHoy_enLaZonaDelTutor_cuentanPorTipo() {
      event(SafetyEventType.ARRIVAL, Instant.parse("2026-11-09T07:00:00Z"));
      event(SafetyEventType.DEPARTURE, Instant.parse("2026-11-09T07:30:00Z"));
      event(SafetyEventType.RETURN, Instant.parse("2026-11-09T07:45:00Z"));
      // 03:00 UTC del lunes es hoy en UTC, pero las 21:00 del domingo en Ciudad de México.
      event(SafetyEventType.NO_ARRIVAL, Instant.parse("2026-11-09T03:00:00Z"));

      DashboardView utc = dashboard("UTC");
      DashboardView mexico = dashboard("America/Mexico_City");

      assertThat(utc.date()).isEqualTo(LocalDate.of(2026, 11, 9));
      assertThat(utc.today())
          .containsEntry(SafetyEventType.ARRIVAL, 1L)
          .containsEntry(SafetyEventType.DEPARTURE, 1L)
          .containsEntry(SafetyEventType.RETURN, 1L)
          .containsEntry(SafetyEventType.NO_ARRIVAL, 1L);
      assertThat(mexico.timeZone()).isEqualTo(ZoneId.of("America/Mexico_City"));
      assertThat(mexico.today())
          .containsEntry(SafetyEventType.ARRIVAL, 1L)
          .doesNotContainKey(SafetyEventType.NO_ARRIVAL);
    }

    @Test
    void dashboard_zonaInvalidaOTutorAjeno_respondeVal001YFam004() {
      Guardian jorge = scenario.fakes.guardian("Jorge");

      assertThat(
              service.dashboard(scenario.laura.id(), scenario.group.id(), "-06:00").error().code())
          .isEqualTo("VAL-001");
      assertThat(service.dashboard(jorge.id(), scenario.group.id(), "UTC").error().code())
          .isEqualTo("FAM-004");
      assertThat(
              service
                  .dashboard(scenario.laura.id(), scenario.group.id(), null)
                  .orElseThrow()
                  .timeZone())
          .isEqualTo(ZoneId.of("UTC"));
    }
  }

  @Nested
  @Tag("RF-055")
  class Statistics {

    private StatisticsView stats(String period) {
      return service
          .statistics(scenario.laura.id(), scenario.group.id(), period, "UTC", null, null)
          .orElseThrow();
    }

    @Test
    void porDia_ultimos30Dias_sinHuecosYConLosConteos() {
      event(SafetyEventType.ARRIVAL, Instant.parse("2026-11-09T08:00:00Z"));
      event(SafetyEventType.ARRIVAL, Instant.parse("2026-11-08T08:00:00Z"));
      event(SafetyEventType.NO_ARRIVAL, Instant.parse("2026-11-08T09:00:00Z"));
      event(SafetyEventType.ARRIVAL, Instant.parse("2026-10-01T08:00:00Z"));

      StatisticsView view = stats("day");

      assertThat(view.buckets()).hasSize(31);
      assertThat(view.buckets().getFirst().periodStart()).isEqualTo(LocalDate.of(2026, 10, 10));
      assertThat(view.buckets().getLast().periodStart()).isEqualTo(LocalDate.of(2026, 11, 9));
      StatisticsBucket sunday =
          view.buckets().stream()
              .filter(b -> b.periodStart().equals(LocalDate.of(2026, 11, 8)))
              .findFirst()
              .orElseThrow();
      assertThat(sunday.count(SafetyEventType.ARRIVAL)).isEqualTo(1);
      assertThat(sunday.count(SafetyEventType.NO_ARRIVAL)).isEqualTo(1);
      assertThat(sunday.total()).isEqualTo(2);
      assertThat(view.buckets().stream().mapToLong(StatisticsBucket::total).sum()).isEqualTo(3);
    }

    @Test
    void porSemanaYMes_agrupaEnSemanasIsoYMesesCalendario() {
      event(SafetyEventType.DEPARTURE, Instant.parse("2026-11-09T08:00:00Z"));
      event(SafetyEventType.DEPARTURE, Instant.parse("2026-11-08T08:00:00Z"));
      event(SafetyEventType.RETURN, Instant.parse("2026-10-20T08:00:00Z"));

      StatisticsView weeks = stats("WEEK");
      StatisticsView months = stats("month");

      assertThat(weeks.buckets().getLast().periodStart()).isEqualTo(LocalDate.of(2026, 11, 9));
      assertThat(weeks.buckets().getLast().count(SafetyEventType.DEPARTURE)).isEqualTo(1);
      assertThat(weeks.buckets().get(weeks.buckets().size() - 2).count(SafetyEventType.DEPARTURE))
          .isEqualTo(1);
      assertThat(weeks.buckets())
          .allSatisfy(b ->
              assertThat(b.periodStart().getDayOfWeek()).isEqualTo(java.time.DayOfWeek.MONDAY));
      assertThat(months.buckets())
          .extracting(StatisticsBucket::periodStart)
          .containsExactly(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 1));
      assertThat(months.buckets().getFirst().count(SafetyEventType.RETURN)).isEqualTo(1);
      assertThat(months.availableFrom()).isEqualTo(Instant.parse("2026-10-10T12:00:00Z"));
    }

    @Test
    void estadisticas_filtroPorMenorYValidaciones() {
      event(SafetyEventType.ARRIVAL, Instant.parse("2026-11-09T08:00:00Z"));
      ChildView leo = scenario.child("Leo");

      StatisticsView onlyLeo =
          service
              .statistics(
                  scenario.laura.id(),
                  scenario.group.id(),
                  "day",
                  "UTC",
                  leo.childId().value(),
                  null)
              .orElseThrow();

      assertThat(onlyLeo.buckets().stream().mapToLong(StatisticsBucket::total).sum()).isZero();
      assertThat(
              service
                  .statistics(scenario.laura.id(), scenario.group.id(), "year", "UTC", null, null)
                  .error()
                  .code())
          .isEqualTo("VAL-001");
      assertThat(
              service
                  .statistics(
                      scenario.laura.id(),
                      scenario.group.id(),
                      "day",
                      "UTC",
                      UUID.randomUUID(),
                      null)
                  .error()
                  .code())
          .isEqualTo("CHD-001");
    }
  }
}
