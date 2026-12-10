package mx.saferoute.app.feature.destinations.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Cuerpos JSON de los destinos (SDD §7.6, ETS §3.3). */
public final class DestinationDtos {

  private DestinationDtos() {}

  public static final class DestinationDto {
    public @Nullable String destinationId;
    public @Nullable String name;
    public @Nullable String icon;
    public @Nullable String address;
    public double latitude;
    public double longitude;
    public int radiusMeters;
    public @Nullable String timeZoneId;
    public @Nullable List<String> childIds;
    public @Nullable List<ScheduleDto> schedules;
    public @Nullable String status;
    public @Nullable List<SyncDto> syncStatus;
  }

  public static final class ScheduleDto {
    public @Nullable String recurrenceType;
    public @Nullable String specificDate;
    public @Nullable List<String> daysOfWeek;
    public @Nullable String windowStartTime;
    public @Nullable String windowEndTime;
    public @Nullable String expectedArrivalTime;
    public @Nullable Integer toleranceMinutes;
  }

  public static final class SyncDto {
    public @Nullable String childId;
    public @Nullable String status;
  }

  public static final class DestinationRequest {
    public String name = "";
    public String icon = "other";
    public @Nullable String address;
    public double latitude;
    public double longitude;
    public int radiusMeters;
    public String timeZoneId = "UTC";
    public List<String> childIds = List.of();
    public List<ScheduleDto> schedules = List.of();
  }

  public static final class StatusRequest {
    public String status = "";
  }
}
