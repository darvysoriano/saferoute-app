package mx.saferoute.app.feature.dashboard.data;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mx.saferoute.app.core.data.ChildStatusEntity;
import mx.saferoute.app.core.data.DashboardSummaryEntity;
import mx.saferoute.app.core.data.DestinationNameEntity;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.BucketDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.ChildDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DashboardDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DestinationDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.DeviceDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.EventCountsDto;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos.StatisticsDto;
import org.jspecify.annotations.Nullable;

/**
 * Conversión entre JSON, modelo y caché del panel. Una respuesta incompleta lanza {@link
 * MalformedResponseException}: es un error del contrato, no se muestra a medias. Un menor sin
 * identificador se descarta.
 */
public final class DashboardMapper {

  private DashboardMapper() {}

  /** El servidor respondió algo que no cumple el contrato. */
  public static final class MalformedResponseException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public MalformedResponseException(String message) {
      super(message);
    }
  }

  // ------------------------------------------------------------------ JSON → modelo

  public static Dashboard toModel(DashboardDto dto, Instant fetchedAt) {
    List<ChildStatus> children = new ArrayList<>();
    if (dto.children != null) {
      for (ChildDto child : dto.children) {
        if (child.childId != null) {
          children.add(child(child));
        }
      }
    }
    return new Dashboard(
        date(require(dto.date, "date")),
        require(dto.timeZone, "timeZone"),
        counts(dto.today),
        List.copyOf(children),
        fetchedAt);
  }

  public static Statistics toModel(StatisticsDto dto) {
    List<Statistics.Bucket> buckets = new ArrayList<>();
    if (dto.buckets != null) {
      for (BucketDto bucket : dto.buckets) {
        buckets.add(
            new Statistics.Bucket(
                date(require(bucket.periodStart, "periodStart")), counts(bucket.counts)));
      }
    }
    try {
      return new Statistics(
          StatisticsPeriod.valueOf(require(dto.period, "period").toUpperCase(Locale.ROOT)),
          ZoneId.of(require(dto.timeZone, "timeZone")),
          instant(require(dto.availableFrom, "availableFrom")),
          List.copyOf(buckets));
    } catch (IllegalArgumentException | DateTimeException e) {
      throw new MalformedResponseException("period/timeZone");
    }
  }

  /** Destinos sin identificador o nombre se omiten. */
  public static List<DestinationNameEntity> toEntities(
      String familyGroupId, List<DestinationDto> destinations) {
    List<DestinationNameEntity> entities = new ArrayList<>();
    for (DestinationDto dto : destinations) {
      if (dto.destinationId == null || dto.name == null) {
        continue;
      }
      DestinationNameEntity entity = new DestinationNameEntity();
      entity.destinationId = dto.destinationId;
      entity.familyGroupId = familyGroupId;
      entity.name = dto.name;
      entity.timeZoneId = dto.timeZoneId == null ? "UTC" : dto.timeZoneId;
      entities.add(entity);
    }
    return entities;
  }

  private static ChildStatus child(ChildDto dto) {
    DeviceDto device = dto.device;
    return new ChildStatus(
        require(dto.childId, "childId"),
        dto.displayName == null ? "" : dto.displayName,
        ChildState.from(dto.status),
        dto.currentDestinationId,
        dto.nextDestinationId,
        optionalInstant(dto.nextWindowStartsAt),
        device == null
            ? null
            : new ChildStatus.DeviceState(
                device.locationPermission == null ? "unknown" : device.locationPermission,
                device.isPreciseLocation,
                device.isBatteryOptimizationExempt,
                device.pairingStatus == null ? "unknown" : device.pairingStatus,
                device.batteryLevel,
                optionalInstant(device.lastSeenAt)));
  }

  private static EventCounts counts(@Nullable EventCountsDto dto) {
    return dto == null
        ? EventCounts.ZERO
        : new EventCounts(
            dto.total,
            dto.arrivals,
            dto.lateArrivals,
            dto.departures,
            dto.noArrivals,
            dto.reEntries,
            dto.deviceAlerts);
  }

  // ------------------------------------------------------------------ modelo ↔ caché

  public static DashboardSummaryEntity toSummaryEntity(String familyGroupId, Dashboard dashboard) {
    DashboardSummaryEntity entity = new DashboardSummaryEntity();
    entity.familyGroupId = familyGroupId;
    entity.date = dashboard.date().toString();
    entity.timeZone = dashboard.timeZone();
    EventCounts today = dashboard.today();
    entity.total = today.total();
    entity.arrivals = today.arrivals();
    entity.lateArrivals = today.lateArrivals();
    entity.departures = today.departures();
    entity.noArrivals = today.noArrivals();
    entity.reEntries = today.reEntries();
    entity.deviceAlerts = today.deviceAlerts();
    entity.fetchedAtMillis = dashboard.fetchedAt().toEpochMilli();
    return entity;
  }

  public static List<ChildStatusEntity> toChildEntities(String familyGroupId, Dashboard dashboard) {
    List<ChildStatusEntity> entities = new ArrayList<>();
    int position = 0;
    for (ChildStatus child : dashboard.children()) {
      ChildStatusEntity entity = new ChildStatusEntity();
      entity.childId = child.childId();
      entity.familyGroupId = familyGroupId;
      entity.position = position++;
      entity.displayName = child.displayName();
      entity.status = child.state().apiValue();
      entity.currentDestinationId = child.currentDestinationId();
      entity.nextDestinationId = child.nextDestinationId();
      entity.nextWindowStartsAtMillis = millis(child.nextWindowStartsAt());
      ChildStatus.DeviceState device = child.device();
      entity.hasDevice = device != null;
      if (device != null) {
        entity.locationPermission = device.locationPermission();
        entity.isPreciseLocation = device.isPreciseLocation();
        entity.isBatteryOptimizationExempt = device.isBatteryOptimizationExempt();
        entity.pairingStatus = device.pairingStatus();
        entity.batteryLevel = device.batteryLevel();
        entity.lastSeenAtMillis = millis(device.lastSeenAt());
      }
      entities.add(entity);
    }
    return entities;
  }

  public static Dashboard fromEntities(
      DashboardSummaryEntity summary, List<ChildStatusEntity> children) {
    List<ChildStatus> cards = new ArrayList<>();
    for (ChildStatusEntity entity : children) {
      cards.add(
          new ChildStatus(
              entity.childId,
              entity.displayName,
              ChildState.from(entity.status),
              entity.currentDestinationId,
              entity.nextDestinationId,
              instant(entity.nextWindowStartsAtMillis),
              entity.hasDevice
                  ? new ChildStatus.DeviceState(
                      entity.locationPermission == null ? "unknown" : entity.locationPermission,
                      entity.isPreciseLocation,
                      entity.isBatteryOptimizationExempt,
                      entity.pairingStatus == null ? "unknown" : entity.pairingStatus,
                      entity.batteryLevel,
                      instant(entity.lastSeenAtMillis))
                  : null));
    }
    return new Dashboard(
        LocalDate.parse(summary.date),
        summary.timeZone,
        new EventCounts(
            summary.total,
            summary.arrivals,
            summary.lateArrivals,
            summary.departures,
            summary.noArrivals,
            summary.reEntries,
            summary.deviceAlerts),
        List.copyOf(cards),
        Instant.ofEpochMilli(summary.fetchedAtMillis));
  }

  // ------------------------------------------------------------------ auxiliares

  private static String require(@Nullable String value, String field) {
    if (value == null || value.isBlank()) {
      throw new MalformedResponseException("Falta " + field);
    }
    return value;
  }

  private static LocalDate date(String value) {
    try {
      return LocalDate.parse(value);
    } catch (DateTimeException e) {
      throw new MalformedResponseException("Fecha inválida");
    }
  }

  private static Instant instant(String value) {
    try {
      return Instant.parse(value);
    } catch (DateTimeException e) {
      throw new MalformedResponseException("Instante inválido");
    }
  }

  private static @Nullable Instant optionalInstant(@Nullable String value) {
    return value == null ? null : instant(value);
  }

  private static @Nullable Instant instant(@Nullable Long millis) {
    return millis == null ? null : Instant.ofEpochMilli(millis);
  }

  private static @Nullable Long millis(@Nullable Instant instant) {
    return instant == null ? null : instant.toEpochMilli();
  }
}
