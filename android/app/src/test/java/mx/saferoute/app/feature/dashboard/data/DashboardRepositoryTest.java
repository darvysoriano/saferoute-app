package mx.saferoute.app.feature.dashboard.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import mx.saferoute.app.core.data.FakeDashboardDao;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Loaded;
import mx.saferoute.app.core.network.RemoteException;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DashboardDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DestinationDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.StatisticsDto;
import org.junit.Test;

/** Panel con caché en Room y estadísticas sin caché (RF-043, RF-055). */
public class DashboardRepositoryTest {

  private static final ZoneId MEXICO = ZoneId.of("America/Mexico_City");

  private final FakeRemote remote = new FakeRemote();
  private final FakeDashboardDao dao = new FakeDashboardDao();
  private final DashboardRepository repository =
      new DashboardRepository(
          remote, dao, Clock.fixed(Instant.parse("2026-11-09T18:00:00Z"), ZoneOffset.UTC));

  @Test
  public void loadDashboard_conRed_guardaEnCacheYPideLaZona() {
    Loaded<Dashboard> loaded = repository.loadDashboard("g", MEXICO);

    assertFalse(loaded.isFromCache());
    assertNull(loaded.error());
    assertEquals("America/Mexico_City", remote.lastTimeZone);
    assertEquals(2, dao.findChildren("g").size());
    assertEquals(4, dao.findSummary("g").total);
  }

  @Test
  public void loadDashboard_sinRed_devuelveLaCopiaConElError() {
    repository.loadDashboard("g", MEXICO);
    remote.failure = new IOException("sin red");

    Loaded<Dashboard> loaded = repository.loadDashboard("g", MEXICO);

    assertTrue(loaded.isFromCache());
    assertEquals(LoadError.OFFLINE, loaded.error());
    assertEquals("Sofía", loaded.value().children().get(0).displayName());
  }

  @Test
  public void loadDashboard_sinRedNiCache_falla() {
    remote.failure = new RemoteException(403, "HTTP 403");

    Loaded<Dashboard> loaded = repository.loadDashboard("g", MEXICO);

    assertNull(loaded.value());
    assertEquals(LoadError.FORBIDDEN, loaded.error());
  }

  @Test
  public void loadDashboard_respuestaMalformada_usaCacheConErrorDeServidor() {
    remote.dashboard.date = null;

    Loaded<Dashboard> loaded = repository.loadDashboard("g", MEXICO);

    assertEquals(LoadError.SERVER, loaded.error());
    assertNull(loaded.value());
  }

  @Test
  public void loadDashboard_menorDadoDeBaja_desapareceDeLaCache() {
    repository.loadDashboard("g", MEXICO);
    remote.dashboard.children = List.of(remote.dashboard.children.get(0));

    repository.loadDashboard("g", MEXICO);

    assertEquals(1, dao.findChildren("g").size());
  }

  @Test
  public void loadStatistics_conYSinRed_noUsaCache() {
    Loaded<Statistics> loaded =
        repository.loadStatistics("g", StatisticsPeriod.MONTH, MEXICO, "c1", null);
    assertEquals(StatisticsPeriod.MONTH, loaded.value().period());
    assertEquals("month", remote.lastPeriod);
    assertEquals("c1", remote.lastChildId);

    remote.failure = new IOException("sin red");
    Loaded<Statistics> offline =
        repository.loadStatistics("g", StatisticsPeriod.DAY, MEXICO, null, null);
    assertNull(offline.value());
    assertEquals(LoadError.OFFLINE, offline.error());

    remote.failure = null;
    remote.statistics.period = "year";
    assertEquals(
        LoadError.SERVER,
        repository.loadStatistics("g", StatisticsPeriod.DAY, MEXICO, null, null).error());
  }

  @Test
  public void opciones_menoresYDestinos_salenDeLaCacheAunSinRed() {
    repository.loadDashboard("g", MEXICO);
    assertEquals(
        List.of(new NamedOption("c1", "Sofía"), new NamedOption("c2", "Mateo")),
        repository.children("g"));
    assertEquals(List.of(new NamedOption("d1", "Escuela")), repository.destinations("g"));

    remote.failure = new IOException("sin red");
    assertEquals(List.of(new NamedOption("d1", "Escuela")), repository.destinations("g"));
  }

  private static final class FakeRemote implements DashboardRemote {
    DashboardDto dashboard = DashboardFixtures.dashboard();
    StatisticsDto statistics = DashboardFixtures.statistics("month", "2026-10-01", "2026-11-01");
    IOException failure;
    String lastTimeZone;
    String lastPeriod;
    String lastChildId;

    @Override
    public DashboardDto dashboard(String familyGroupId, String timeZone) throws IOException {
      if (failure != null) {
        throw failure;
      }
      lastTimeZone = timeZone;
      return dashboard;
    }

    @Override
    public StatisticsDto statistics(
        String familyGroupId, String period, String timeZone, String childId, String destinationId)
        throws IOException {
      if (failure != null) {
        throw failure;
      }
      lastPeriod = period;
      lastChildId = childId;
      statistics.period = statistics.period.equals("year") ? "year" : period;
      return statistics;
    }

    @Override
    public List<DestinationDto> destinations(String familyGroupId) throws IOException {
      if (failure != null) {
        throw failure;
      }
      DestinationDto school = new DestinationDto();
      school.destinationId = "d1";
      school.name = "Escuela";
      school.timeZoneId = "America/Mexico_City";
      return List.of(school);
    }
  }
}
