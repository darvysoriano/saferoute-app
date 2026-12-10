package mx.saferoute.app.feature.dashboard.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Cuerpos JSON del panel, las estadísticas y los destinos (docs/api/openapi.yaml). Campos públicos
 * para Moshi; todo es opcional y {@link DashboardMapper} valida.
 */
public final class DashboardDtos {

  private DashboardDtos() {}

  /** GET /family-groups/{id}/dashboard. */
  public static final class DashboardDto {
    public @Nullable String date;
    public @Nullable String timeZone;
    public @Nullable EventCountsDto today;
    public @Nullable List<ChildDto> children;
  }

  public static final class ChildDto {
    public @Nullable String childId;
    public @Nullable String displayName;
    public @Nullable String status;
    public @Nullable String currentDestinationId;
    public @Nullable String nextDestinationId;
    public @Nullable String nextWindowStartsAt;
    public @Nullable DeviceDto device;
  }

  public static final class DeviceDto {
    public @Nullable String locationPermission;
    public boolean isPreciseLocation;
    public boolean isBatteryOptimizationExempt;
    public @Nullable String pairingStatus;
    public @Nullable Integer batteryLevel;
    public @Nullable String lastSeenAt;
  }

  public static final class EventCountsDto {
    public long total;
    public long arrivals;
    public long lateArrivals;
    public long departures;
    public long noArrivals;
    public long reEntries;
    public long deviceAlerts;
  }

  /** GET /family-groups/{id}/statistics. */
  public static final class StatisticsDto {
    public @Nullable String period;
    public @Nullable String timeZone;
    public @Nullable String availableFrom;
    public @Nullable List<BucketDto> buckets;
  }

  public static final class BucketDto {
    public @Nullable String periodStart;
    public @Nullable EventCountsDto counts;
  }

  /** Elemento de GET /family-groups/{id}/destinations; Moshi ignora los demás campos. */
  public static final class DestinationDto {
    public @Nullable String destinationId;
    public @Nullable String name;
    public @Nullable String timeZoneId;
  }
}
