package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.HistoryPage;
import mx.saferoute.application.dto.HistoryQuery;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.DedupKey;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.Guardian;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Historial (RF-052, CU-16, CA-08). El reloj está en el lunes 2026-11-09 a las 12:00 UTC. */
@Tag("RF-052")
class HistoryServiceTest {

  private VigilanceScenario scenario;
  private HistoryService service;
  private ChildView leo;
  private Guardian jorge;

  @BeforeEach
  void setUp() {
    scenario = new VigilanceScenario();
    service = scenario.fakes.historyService();
    leo = scenario.child("Leo");
    jorge = scenario.fakes.guardian("Jorge");
    scenario.fakes.groupOwnedBy(jorge);
  }

  private SafetyEvent event(
      SafetyEventType type, ChildId child, DestinationId destination, Instant at) {
    SafetyEvent event =
        SafetyEvent.record(
            type,
            child,
            null,
            destination,
            at,
            null,
            DetectedBy.GEOFENCE_DWELL,
            new DedupKey(type + ":" + UUID.randomUUID()));
    scenario.fakes.safetyEvents.insertIfAbsent(event);
    return event;
  }

  private Instant hoursAgo(int hours) {
    return scenario.now().minus(Duration.ofHours(hours));
  }

  private static HistoryQuery query() {
    return new HistoryQuery(null, null, Set.of(), null, null, false, null, 50);
  }

  private HistoryPage group(HistoryQuery query) {
    return service.groupHistory(scenario.laura.id(), scenario.group.id(), query).orElseThrow();
  }

  /** CA-08: orden cronológico descendente por defecto. */
  @Test
  void groupHistory_sinFiltros_devuelveLosEventosDelGrupoDelMasRecienteAlMasAntiguo() {
    DestinationId school = scenario.school.destinationId();
    SafetyEvent oldest =
        event(SafetyEventType.ARRIVAL, scenario.sofia.childId(), school, hoursAgo(30));
    SafetyEvent middle =
        event(SafetyEventType.DEPARTURE, scenario.sofia.childId(), school, hoursAgo(20));
    SafetyEvent newest = event(SafetyEventType.ARRIVAL, leo.childId(), school, hoursAgo(2));

    assertThat(group(query()).items())
        .extracting(HistoryItem::safetyEventId)
        .containsExactly(newest.id(), middle.id(), oldest.id());
  }

  /** CA-08: filtros por menor y tipo. */
  @Test
  void groupHistory_filtrosPorMenorTipoDestinoYFechas_soloDevuelveLosQueCoinciden() {
    DestinationId school = scenario.school.destinationId();
    DestinationId other = DestinationId.newId();
    SafetyEvent target =
        event(SafetyEventType.DEPARTURE, scenario.sofia.childId(), school, hoursAgo(5));
    event(SafetyEventType.ARRIVAL, scenario.sofia.childId(), school, hoursAgo(6));
    event(SafetyEventType.DEPARTURE, leo.childId(), school, hoursAgo(4));
    event(SafetyEventType.DEPARTURE, scenario.sofia.childId(), other, hoursAgo(3));
    event(SafetyEventType.DEPARTURE, scenario.sofia.childId(), school, hoursAgo(50));

    HistoryPage page =
        group(
            new HistoryQuery(
                scenario.sofia.childId().value(),
                school.value(),
                Set.of("departure", "RETURN"),
                hoursAgo(24),
                scenario.now(),
                false,
                null,
                50));

    assertThat(page.items()).extracting(HistoryItem::safetyEventId).containsExactly(target.id());
  }

  @Test
  void groupHistory_paginasConCursorYOrdenAscendente_recorrenTodoSinRepetir() {
    DestinationId school = scenario.school.destinationId();
    List<SafetyEvent> events =
        List.of(
            event(SafetyEventType.ARRIVAL, scenario.sofia.childId(), school, hoursAgo(5)),
            event(SafetyEventType.DEPARTURE, scenario.sofia.childId(), school, hoursAgo(4)),
            event(SafetyEventType.RETURN, scenario.sofia.childId(), school, hoursAgo(4)),
            event(SafetyEventType.NO_ARRIVAL, leo.childId(), school, hoursAgo(3)),
            event(SafetyEventType.ARRIVAL, leo.childId(), school, hoursAgo(1)));

    HistoryPage first = group(new HistoryQuery(null, null, Set.of(), null, null, true, null, 2));
    HistoryPage second =
        group(new HistoryQuery(null, null, Set.of(), null, null, true, first.nextCursor(), 2));
    HistoryPage third =
        group(new HistoryQuery(null, null, Set.of(), null, null, true, second.nextCursor(), 2));

    assertThat(first.items()).hasSize(2);
    assertThat(second.items()).hasSize(2);
    assertThat(third.items()).hasSize(1);
    assertThat(third.nextCursor()).isNull();
    assertThat(
            List.of(first, second, third).stream()
                .flatMap(page -> page.items().stream())
                .map(HistoryItem::safetyEventId)
                .toList())
        .containsExactlyInAnyOrderElementsOf(events.stream().map(SafetyEvent::id).toList())
        .doesNotHaveDuplicates();
    assertThat(first.items().getFirst().occurredAt()).isEqualTo(hoursAgo(5));
  }

  /** CU-16 3a: más de 30 días se recorta e informa. */
  @Test
  void groupHistory_rangoMayorALaRetencion_seRecortaEInforma() {
    event(
        SafetyEventType.ARRIVAL,
        scenario.sofia.childId(),
        scenario.school.destinationId(),
        hoursAgo(24 * 31));

    HistoryPage page =
        group(
            new HistoryQuery(
                null,
                null,
                Set.of(),
                scenario.now().minus(Duration.ofDays(60)),
                null,
                false,
                null,
                50));

    assertThat(page.isRangeTruncated()).isTrue();
    assertThat(page.availableFrom()).isEqualTo(scenario.now().minus(HistoryService.RETENTION));
    assertThat(page.items()).isEmpty();
  }

  /** RF-051: la consulta de ubicación aparece con el tutor que la hizo. */
  @Test
  @Tag("RF-051")
  void childHistory_consultaDeUbicacion_muestraAlTutor() {
    SafetyEvent query =
        SafetyEvent.locationQuery(
            scenario.sofia.childId(),
            scenario.laura.id(),
            hoursAgo(1),
            new DedupKey("LQ:" + UUID.randomUUID()));
    scenario.fakes.safetyEvents.insertIfAbsent(query);

    HistoryItem item =
        service
            .childHistory(scenario.laura.id(), scenario.sofia.childId(), query())
            .orElseThrow()
            .items()
            .getFirst();

    assertThat(item.type()).isEqualTo(SafetyEventType.LOCATION_QUERY);
    assertThat(item.actorGuardianId()).isEqualTo(scenario.laura.id());
    assertThat(item.hasLocation()).isFalse();
  }

  @Test
  void historial_tutorAjenoOMenorAjeno_respondeFam004YChd001() {
    assertThat(service.groupHistory(jorge.id(), scenario.group.id(), query()).error().code())
        .isEqualTo("FAM-004");
    assertThat(service.childHistory(jorge.id(), scenario.sofia.childId(), query()).error().code())
        .isEqualTo("FAM-004");
    assertThat(service.childHistory(scenario.laura.id(), ChildId.newId(), query()).error().code())
        .isEqualTo("CHD-001");
    assertThat(
            service
                .groupHistory(scenario.laura.id(), FamilyGroupId.newId(), query())
                .error()
                .code())
        .isEqualTo("FAM-001");
    assertThat(
            service
                .groupHistory(
                    scenario.laura.id(),
                    scenario.group.id(),
                    new HistoryQuery(
                        UUID.randomUUID(), null, Set.of(), null, null, false, null, 50))
                .error()
                .code())
        .isEqualTo("CHD-001");
  }

  @Test
  void historial_parametrosInvalidos_respondeVal001() {
    List<HistoryQuery> invalid =
        List.of(
            new HistoryQuery(null, null, Set.of(), null, null, false, null, 0),
            new HistoryQuery(null, null, Set.of(), null, null, false, null, 101),
            new HistoryQuery(null, null, Set.of("TELEPORT"), null, null, false, null, 10),
            new HistoryQuery(null, null, Set.of(), scenario.now(), hoursAgo(1), false, null, 10),
            new HistoryQuery(null, null, Set.of(), null, null, false, "no-es-cursor", 10));

    assertThat(invalid)
        .allSatisfy(q ->
            assertThat(
                    service
                        .groupHistory(scenario.laura.id(), scenario.group.id(), q)
                        .error()
                        .code())
                .isEqualTo("VAL-001"));
  }

  @Test
  void historial_eventosDeUnaLlegadaReal_aparecenConSuOrigen() {
    scenario.openWindow();
    scenario.send(scenario.dwellInside());

    HistoryItem arrival = group(query()).items().getFirst();

    assertThat(arrival.type()).isEqualTo(SafetyEventType.ARRIVAL);
    assertThat(arrival.detectedBy()).isEqualTo("geofence_dwell");
    assertThat(arrival.hasLocation()).isTrue();
  }
}
