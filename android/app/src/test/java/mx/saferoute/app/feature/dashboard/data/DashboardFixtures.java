package mx.saferoute.app.feature.dashboard.data;

import java.util.List;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.BucketDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.ChildDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DashboardDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DeviceDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.EventCountsDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.StatisticsDto;

/** Respuestas de ejemplo del API: lunes 9 de noviembre de 2026 en Ciudad de México. */
final class DashboardFixtures {

  private DashboardFixtures() {}

  static DashboardDto dashboard() {
    DashboardDto dto = new DashboardDto();
    dto.date = "2026-11-09";
    dto.timeZone = "America/Mexico_City";
    dto.today = counts(4, 2, 1, 1, 0, 1);
    ChildDto sofia = new ChildDto();
    sofia.childId = "c1";
    sofia.displayName = "Sofía";
    sofia.status = "at_destination";
    sofia.currentDestinationId = "d1";
    sofia.nextWindowStartsAt = "2026-11-10T13:00:00Z";
    DeviceDto device = new DeviceDto();
    device.locationPermission = "always";
    device.isPreciseLocation = true;
    device.isBatteryOptimizationExempt = true;
    device.pairingStatus = "active";
    device.batteryLevel = 80;
    device.lastSeenAt = "2026-11-09T17:55:00Z";
    sofia.device = device;
    ChildDto mateo = new ChildDto();
    mateo.childId = "c2";
    mateo.displayName = "Mateo";
    mateo.status = "teleporting";
    ChildDto anonymous = new ChildDto();
    anonymous.displayName = "Sin id";
    dto.children = List.of(sofia, mateo, anonymous);
    return dto;
  }

  static EventCountsDto counts(
      long total, long arrivals, long late, long departures, long noArrivals, long reEntries) {
    EventCountsDto dto = new EventCountsDto();
    dto.total = total;
    dto.arrivals = arrivals;
    dto.lateArrivals = late;
    dto.departures = departures;
    dto.noArrivals = noArrivals;
    dto.reEntries = reEntries;
    return dto;
  }

  static StatisticsDto statistics(String period, String... periodStarts) {
    StatisticsDto dto = new StatisticsDto();
    dto.period = period;
    dto.timeZone = "America/Mexico_City";
    dto.availableFrom = "2026-10-10T18:00:00Z";
    dto.buckets =
        java.util.Arrays.stream(periodStarts)
            .map(start -> {
              BucketDto bucket = new BucketDto();
              bucket.periodStart = start;
              bucket.counts = counts(3, 1, 0, 1, 1, 0);
              return bucket;
            })
            .toList();
    return dto;
  }
}
