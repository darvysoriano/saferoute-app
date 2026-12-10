package mx.saferoute.app.feature.dashboard.data;

import java.io.IOException;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.ChildStatusEntity;
import mx.saferoute.app.core.data.DashboardDao;
import mx.saferoute.app.core.data.DashboardSummaryEntity;
import mx.saferoute.app.core.data.DestinationNameEntity;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.core.network.RemoteException;
import org.jspecify.annotations.Nullable;

/**
 * Panel y estadísticas del grupo. El panel se guarda en Room y, sin red, se muestra la última copia
 * con su hora. Las estadísticas se calculan en el servidor y no se guardan. Métodos bloqueantes:
 * se llaman desde un hilo de fondo.
 */
@Singleton
public final class DashboardRepository {

  private final DashboardRemote remote;
  private final DashboardDao dao;
  private final Clock clock;

  @Inject
  public DashboardRepository(DashboardRemote remote, DashboardDao dao, Clock clock) {
    this.remote = remote;
    this.dao = dao;
    this.clock = clock;
  }

  public Loaded<Dashboard> loadDashboard(String familyGroupId, ZoneId zone) {
    try {
      Dashboard dashboard =
          DashboardMapper.toModel(remote.dashboard(familyGroupId, zone.getId()), clock.instant());
      dao.replaceDashboard(
          DashboardMapper.toSummaryEntity(familyGroupId, dashboard),
          DashboardMapper.toChildEntities(familyGroupId, dashboard));
      return Loaded.fresh(dashboard);
    } catch (IOException e) {
      return fromCache(familyGroupId, RemoteException.errorOf(e));
    } catch (DashboardMapper.MalformedResponseException e) {
      return fromCache(familyGroupId, LoadError.SERVER);
    }
  }

  public Loaded<Statistics> loadStatistics(
      String familyGroupId,
      StatisticsPeriod period,
      ZoneId zone,
      @Nullable String childId,
      @Nullable String destinationId) {
    try {
      return Loaded.fresh(
          DashboardMapper.toModel(
              remote.statistics(
                  familyGroupId, period.apiValue(), zone.getId(), childId, destinationId)));
    } catch (IOException e) {
      return Loaded.failed(RemoteException.errorOf(e));
    } catch (DashboardMapper.MalformedResponseException e) {
      return Loaded.failed(LoadError.SERVER);
    }
  }

  /** Menores del último panel guardado, para el filtro del historial. */
  public List<NamedOption> children(String familyGroupId) {
    List<NamedOption> options = new ArrayList<>();
    for (ChildStatusEntity child : dao.findChildren(familyGroupId)) {
      options.add(new NamedOption(child.childId, child.displayName));
    }
    return options;
  }

  /**
   * Actualiza los nombres de los destinos para filtros y avisos; sin red devuelve los de la última
   * sincronización.
   */
  public List<NamedOption> destinations(String familyGroupId) {
    try {
      dao.replaceDestinations(
          familyGroupId,
          DashboardMapper.toEntities(familyGroupId, remote.destinations(familyGroupId)));
    } catch (IOException e) {
      // Se usan los nombres guardados.
    }
    List<NamedOption> options = new ArrayList<>();
    for (DestinationNameEntity destination : dao.findDestinations(familyGroupId)) {
      options.add(new NamedOption(destination.destinationId, destination.name));
    }
    return options;
  }

  private Loaded<Dashboard> fromCache(String familyGroupId, LoadError error) {
    DashboardSummaryEntity summary = dao.findSummary(familyGroupId);
    if (summary == null) {
      return Loaded.failed(error);
    }
    return Loaded.cached(
        DashboardMapper.fromEntities(summary, dao.findChildren(familyGroupId)), error);
  }
}
