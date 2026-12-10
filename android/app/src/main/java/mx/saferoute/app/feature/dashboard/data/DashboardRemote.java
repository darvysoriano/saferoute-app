package mx.saferoute.app.feature.dashboard.data;

import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.network.ApiCalls;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DashboardDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DestinationDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.StatisticsDto;
import org.jspecify.annotations.Nullable;

/** Fuente remota del panel; aísla Retrofit del repositorio para probarlo sin red. */
public interface DashboardRemote {

  DashboardDto dashboard(String familyGroupId, String timeZone) throws IOException;

  StatisticsDto statistics(
      String familyGroupId,
      String period,
      String timeZone,
      @Nullable String childId,
      @Nullable String destinationId)
      throws IOException;

  List<DestinationDto> destinations(String familyGroupId) throws IOException;

  static DashboardRemote of(DashboardApi api) {
    return new DashboardRemote() {
      @Override
      public DashboardDto dashboard(String familyGroupId, String timeZone) throws IOException {
        return ApiCalls.execute(api.dashboard(familyGroupId, timeZone));
      }

      @Override
      public StatisticsDto statistics(
          String familyGroupId,
          String period,
          String timeZone,
          @Nullable String childId,
          @Nullable String destinationId)
          throws IOException {
        return ApiCalls.execute(
            api.statistics(familyGroupId, period, timeZone, childId, destinationId));
      }

      @Override
      public List<DestinationDto> destinations(String familyGroupId) throws IOException {
        return ApiCalls.execute(api.destinations(familyGroupId));
      }
    };
  }
}
