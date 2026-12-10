package mx.saferoute.app.feature.destinations.data;

import java.io.IOException;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.network.RemoteException;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.DestinationDto;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.ScheduleDto;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.SyncDto;
import org.jspecify.annotations.Nullable;

/** Destinos del grupo (RF-020 a RF-027). Métodos bloqueantes. */
@Singleton
public class DestinationsRepository {

  private final DestinationsRemote remote;

  @Inject
  public DestinationsRepository(DestinationsRemote remote) {
    this.remote = remote;
  }

  public Outcome<List<Destination>> destinations(String familyGroupId) {
    try {
      List<Destination> result = new ArrayList<>();
      for (DestinationDto dto : remote.destinations(familyGroupId)) {
        Destination destination = toModel(dto);
        if (destination != null) {
          result.add(destination);
        }
      }
      return Outcome.success(List.copyOf(result));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** Crea o, con {@code destinationId}, reemplaza el destino (RF-020, RF-025). */
  public Outcome<Destination> save(
      String familyGroupId, @Nullable String destinationId, DestinationForm form) {
    try {
      DestinationDto dto =
          destinationId == null
              ? remote.create(familyGroupId, form.toRequest())
              : remote.update(destinationId, form.toRequest());
      return single(dto);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-025: pausa o reanuda. */
  public Outcome<Destination> setPaused(String destinationId, boolean paused) {
    try {
      return single(remote.changeStatus(destinationId, paused ? "paused" : "active"));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<Boolean> delete(String destinationId) {
    try {
      remote.delete(destinationId);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  private static Outcome<Destination> single(DestinationDto dto) {
    Destination destination = toModel(dto);
    return destination == null
        ? Outcome.failure(LoadError.SERVER, null)
        : Outcome.success(destination);
  }

  static @Nullable Destination toModel(DestinationDto dto) {
    if (dto.destinationId == null || dto.name == null) {
      return null;
    }
    boolean isPending = false;
    if (dto.syncStatus != null) {
      for (SyncDto sync : dto.syncStatus) {
        isPending |= "pending".equals(sync.status);
      }
    }
    return new Destination(
        dto.destinationId,
        dto.name,
        dto.icon == null ? "other" : dto.icon,
        dto.address,
        dto.latitude,
        dto.longitude,
        dto.radiusMeters,
        dto.timeZoneId == null ? "UTC" : dto.timeZoneId,
        dto.childIds == null ? List.of() : List.copyOf(dto.childIds),
        schedule(dto.schedules),
        dto.status == null ? "active" : dto.status,
        isPending);
  }

  /** Primer horario semanal; el editor de la app maneja uno por destino. */
  static DestinationForm.@Nullable Schedule schedule(@Nullable List<ScheduleDto> schedules) {
    if (schedules == null) {
      return null;
    }
    for (ScheduleDto dto : schedules) {
      if ("weekly".equals(dto.recurrenceType) && dto.daysOfWeek != null && dto.windowStartTime != null && dto.windowEndTime != null) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String day : dto.daysOfWeek) {
          try {
            days.add(DayOfWeek.valueOf(day));
          } catch (IllegalArgumentException e) {
            // Día desconocido: se ignora.
          }
        }
        return new DestinationForm.Schedule(
            days,
            hhmm(dto.windowStartTime),
            hhmm(dto.windowEndTime),
            dto.expectedArrivalTime == null ? "" : hhmm(dto.expectedArrivalTime),
            dto.toleranceMinutes == null ? DestinationForm.DEFAULT_TOLERANCE : dto.toleranceMinutes);
      }
    }
    return null;
  }

  /** "07:00:00" → "07:00". */
  static String hhmm(String time) {
    return time.length() > 5 ? time.substring(0, 5) : time;
  }
}
