package mx.saferoute.app.feature.dashboard.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import mx.saferoute.app.core.data.DestinationNameEntity;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DestinationDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.StatisticsDto;
import org.junit.Test;

/** Conversión del panel y las estadísticas (RF-043, RF-055). */
public class DashboardMapperTest {

  private static final Instant FETCHED = Instant.parse("2026-11-09T18:00:00Z");

  @Test
  public void toModel_panelCompleto_convierteMenoresYConteos() {
    Dashboard dashboard = DashboardMapper.toModel(DashboardFixtures.dashboard(), FETCHED);

    assertEquals(LocalDate.of(2026, 11, 9), dashboard.date());
    assertEquals(4, dashboard.today().total());
    assertEquals(1, dashboard.today().lateArrivals());
    assertEquals(2, dashboard.children().size());
    ChildStatus sofia = dashboard.children().get(0);
    assertEquals(ChildState.AT_DESTINATION, sofia.state());
    assertEquals(Instant.parse("2026-11-10T13:00:00Z"), sofia.nextWindowStartsAt());
    assertEquals(Integer.valueOf(80), sofia.device().batteryLevel());
    assertEquals(ChildState.UNKNOWN, dashboard.children().get(1).state());
    assertNull(dashboard.children().get(1).device());
  }

  @Test
  public void toModel_respuestaIncompleta_lanzaMalformed() {
    var noDate = DashboardFixtures.dashboard();
    noDate.date = null;
    assertThrows(
        DashboardMapper.MalformedResponseException.class,
        () -> DashboardMapper.toModel(noDate, FETCHED));
    var badDate = DashboardFixtures.dashboard();
    badDate.date = "9/11/2026";
    assertThrows(
        DashboardMapper.MalformedResponseException.class,
        () -> DashboardMapper.toModel(badDate, FETCHED));
    var badInstant = DashboardFixtures.dashboard();
    badInstant.children.get(0).nextWindowStartsAt = "mañana";
    assertThrows(
        DashboardMapper.MalformedResponseException.class,
        () -> DashboardMapper.toModel(badInstant, FETCHED));
  }

  @Test
  public void toModel_sinConteosNiMenores_usaCeros() {
    var dto = DashboardFixtures.dashboard();
    dto.today = null;
    dto.children = null;
    Dashboard dashboard = DashboardMapper.toModel(dto, FETCHED);
    assertEquals(EventCounts.ZERO, dashboard.today());
    assertTrue(dashboard.children().isEmpty());
  }

  @Test
  public void entidades_idaYVuelta_conservanElPanel() {
    Dashboard dashboard = DashboardMapper.toModel(DashboardFixtures.dashboard(), FETCHED);

    Dashboard restored =
        DashboardMapper.fromEntities(
            DashboardMapper.toSummaryEntity("g", dashboard),
            DashboardMapper.toChildEntities("g", dashboard));

    assertEquals(dashboard, restored);
  }

  @Test
  public void toModel_estadisticas_convierteYValida() {
    Statistics statistics =
        DashboardMapper.toModel(DashboardFixtures.statistics("week", "2026-10-05", "2026-10-12"));
    assertEquals(StatisticsPeriod.WEEK, statistics.period());
    assertEquals(ZoneId.of("America/Mexico_City"), statistics.timeZone());
    assertEquals(2, statistics.buckets().size());

    StatisticsDto badPeriod = DashboardFixtures.statistics("year");
    assertThrows(
        DashboardMapper.MalformedResponseException.class, () -> DashboardMapper.toModel(badPeriod));
    StatisticsDto badZone = DashboardFixtures.statistics("day");
    badZone.timeZone = "Marte/Olympus";
    assertThrows(
        DashboardMapper.MalformedResponseException.class, () -> DashboardMapper.toModel(badZone));
    StatisticsDto empty = DashboardFixtures.statistics("month");
    empty.buckets = null;
    assertTrue(DashboardMapper.toModel(empty).buckets().isEmpty());
  }

  @Test
  public void toEntities_destinos_omiteIncompletosYZonaPorDefecto() {
    DestinationDto school = new DestinationDto();
    school.destinationId = "d1";
    school.name = "Escuela";
    DestinationDto noName = new DestinationDto();
    noName.destinationId = "d2";

    List<DestinationNameEntity> entities =
        DashboardMapper.toEntities("g", List.of(school, noName));

    assertEquals(1, entities.size());
    assertEquals("UTC", entities.get(0).timeZoneId);
    assertEquals("g", entities.get(0).familyGroupId);
  }
}
