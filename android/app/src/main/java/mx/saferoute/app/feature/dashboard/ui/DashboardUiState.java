package mx.saferoute.app.feature.dashboard.ui;

import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.feature.dashboard.data.Dashboard;
import mx.saferoute.app.feature.dashboard.data.Statistics;
import mx.saferoute.app.feature.dashboard.data.StatisticsPeriod;
import org.jspecify.annotations.Nullable;

/**
 * Estado de la pantalla Inicio: panel (RF-043, RF-055) y estadísticas del periodo elegido. Las
 * transiciones son puras para probarlas sin Android.
 */
public record DashboardUiState(
    boolean hasGroup,
    boolean isLoading,
    @Nullable Dashboard dashboard,
    boolean isFromCache,
    @Nullable LoadError error,
    StatisticsPeriod period,
    boolean isStatisticsLoading,
    @Nullable Statistics statistics,
    @Nullable LoadError statisticsError) {

  public static DashboardUiState initial(boolean hasGroup) {
    return new DashboardUiState(
        hasGroup, false, null, false, null, StatisticsPeriod.DAY, false, null, null);
  }

  /** Conserva lo mostrado mientras se actualiza. */
  public DashboardUiState loading() {
    return new DashboardUiState(
        hasGroup, true, dashboard, isFromCache, null, period, isStatisticsLoading, statistics,
        statisticsError);
  }

  public DashboardUiState withDashboard(Loaded<Dashboard> loaded) {
    Dashboard value = loaded.value();
    return new DashboardUiState(
        hasGroup,
        false,
        value != null ? value : dashboard,
        value != null ? loaded.isFromCache() : isFromCache,
        loaded.error(),
        period,
        isStatisticsLoading,
        statistics,
        statisticsError);
  }

  /** Al cambiar de periodo se limpian las estadísticas del anterior. */
  public DashboardUiState loadingStatistics(StatisticsPeriod newPeriod) {
    return new DashboardUiState(
        hasGroup, isLoading, dashboard, isFromCache, error, newPeriod, true,
        newPeriod == period ? statistics : null, null);
  }

  /** Ignora la respuesta de un periodo que el tutor ya cambió. */
  public DashboardUiState withStatistics(StatisticsPeriod requested, Loaded<Statistics> loaded) {
    if (requested != period) {
      return this;
    }
    Statistics value = loaded.value();
    return new DashboardUiState(
        hasGroup, isLoading, dashboard, isFromCache, error, period, false,
        value != null ? value : statistics, loaded.error());
  }

  /** Sin panel que mostrar ni carga en curso. */
  public boolean isEmpty() {
    return !isLoading && (dashboard == null || dashboard.children().isEmpty());
  }
}
