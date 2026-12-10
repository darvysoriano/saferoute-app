package mx.saferoute.app.feature.dashboard.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.feature.dashboard.data.Dashboard;
import mx.saferoute.app.feature.dashboard.data.EventCounts;
import mx.saferoute.app.feature.dashboard.data.Statistics;
import mx.saferoute.app.feature.dashboard.data.StatisticsPeriod;
import org.junit.Test;

/** Transiciones de la pantalla Inicio y textos de las estadísticas. */
public class DashboardUiStateTest {

  private static final Dashboard DASHBOARD =
      new Dashboard(LocalDate.of(2026, 11, 9), "UTC", EventCounts.ZERO, List.of(), Instant.EPOCH);
  private static final Statistics STATISTICS =
      new Statistics(StatisticsPeriod.DAY, ZoneOffset.UTC, Instant.EPOCH, List.of());

  @Test
  public void carga_conservaLoMostradoYLuegoLoReemplaza() {
    DashboardUiState state = DashboardUiState.initial(true).withDashboard(Loaded.fresh(DASHBOARD));

    DashboardUiState loading = state.loading();
    assertTrue(loading.isLoading());
    assertSame(DASHBOARD, loading.dashboard());

    DashboardUiState offline = loading.withDashboard(Loaded.failed(LoadError.OFFLINE));
    assertFalse(offline.isLoading());
    assertSame(DASHBOARD, offline.dashboard());
    assertEquals(LoadError.OFFLINE, offline.error());
    assertTrue(offline.isEmpty());

    DashboardUiState cached = offline.withDashboard(Loaded.cached(DASHBOARD, LoadError.OFFLINE));
    assertTrue(cached.isFromCache());
  }

  @Test
  public void estadisticas_respuestaDeOtroPeriodo_seIgnora() {
    DashboardUiState week =
        DashboardUiState.initial(true)
            .loadingStatistics(StatisticsPeriod.DAY)
            .withStatistics(StatisticsPeriod.DAY, Loaded.fresh(STATISTICS))
            .loadingStatistics(StatisticsPeriod.WEEK);
    assertNull(week.statistics());
    assertTrue(week.isStatisticsLoading());

    DashboardUiState stale = week.withStatistics(StatisticsPeriod.DAY, Loaded.fresh(STATISTICS));
    assertSame(week, stale);

    DashboardUiState failed =
        week.withStatistics(StatisticsPeriod.WEEK, Loaded.failed(LoadError.SERVER));
    assertFalse(failed.isStatisticsLoading());
    assertEquals(LoadError.SERVER, failed.statisticsError());

    DashboardUiState same = failed.loadingStatistics(StatisticsPeriod.WEEK);
    assertNull(same.statisticsError());
  }

  @Test
  public void formatter_etiquetasYBarras() {
    Locale es = Locale.forLanguageTag("es-MX");
    var bucket = new Statistics.Bucket(LocalDate.of(2026, 11, 9), EventCounts.ZERO);
    assertTrue(DashboardFormatter.bucketLabel(bucket, StatisticsPeriod.DAY, es).startsWith("lun"));
    assertEquals("9 nov", DashboardFormatter.bucketLabel(bucket, StatisticsPeriod.WEEK, es).replace(".", ""));
    assertEquals("noviembre 2026", DashboardFormatter.bucketLabel(bucket, StatisticsPeriod.MONTH, es));
    assertEquals(0, DashboardFormatter.barPercent(0, 10));
    assertEquals(0, DashboardFormatter.barPercent(5, 0));
    assertEquals(1, DashboardFormatter.barPercent(1, 1000));
    assertEquals(50, DashboardFormatter.barPercent(5, 10));
    assertEquals(100, DashboardFormatter.barPercent(10, 10));
    assertEquals(5, DashboardFormatter.minutesSince(Instant.EPOCH, Instant.ofEpochSecond(330)));
    assertEquals(0, DashboardFormatter.minutesSince(Instant.ofEpochSecond(60), Instant.EPOCH));
  }
}
