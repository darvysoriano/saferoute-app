package mx.saferoute.application.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceGeofences;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.dto.ScheduleView;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GeofenceSyncStore;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.validation.TimeZones;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationIcon;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.destination.DestinationSchedule;
import mx.saferoute.domain.model.destination.DestinationStatus;
import mx.saferoute.domain.model.destination.Radius;
import mx.saferoute.domain.model.destination.Recurrence;
import mx.saferoute.domain.model.destination.ToleranceMinutes;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.session.SessionWindow;
import mx.saferoute.domain.rule.DestinationAssignmentPolicy;
import mx.saferoute.domain.rule.ScheduleWindow;
import org.jspecify.annotations.Nullable;

/**
 * Casos de uso de los destinos (RF-020 a RF-028, SDD §7.6): alta, consulta, reemplazo, pausa,
 * reanudación y baja de geocercas con sus horarios, y su sincronización con el dispositivo del
 * menor.
 *
 * <p>Cada cambio se refleja en las sesiones de vigilancia en la misma transacción: alta y
 * reanudación las materializan, la edición las replanifica conservando la sesión en curso, y la
 * pausa y la baja las cancelan (RF-025).
 *
 * <p>Cualquier tutor del grupo administra los destinos (política GuardianOfFamily, {@code
 * FAM-004}). Cada cambio sube la versión de configuración de cada menor afectado; el destino
 * aparece pendiente para ese menor hasta que su dispositivo confirma esa versión en el latido. Los
 * eventos de dominio se publican después de confirmar la transacción.
 */
public final class DestinationService {

  private static final int MAX_ADDRESS_LENGTH = 500;

  /** Basta una semana más un día para encontrar la siguiente ocurrencia de un horario semanal. */
  private static final Duration NEXT_WINDOW_HORIZON = Duration.ofDays(8);

  private final FamilyGroupRepository familyGroups;
  private final ChildRepository children;
  private final DestinationRepository destinations;
  private final DeviceRepository devices;
  private final GeofenceSyncStore syncStore;
  private final WatchSessionService watchSessions;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public DestinationService(
      FamilyGroupRepository familyGroups,
      ChildRepository children,
      DestinationRepository destinations,
      DeviceRepository devices,
      GeofenceSyncStore syncStore,
      WatchSessionService watchSessions,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.children = Objects.requireNonNull(children, "children");
    this.destinations = Objects.requireNonNull(destinations, "destinations");
    this.devices = Objects.requireNonNull(devices, "devices");
    this.syncStore = Objects.requireNonNull(syncStore, "syncStore");
    this.watchSessions = Objects.requireNonNull(watchSessions, "watchSessions");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  // -------------------------------------------------------------------------------------------
  // Consulta
  // -------------------------------------------------------------------------------------------

  /** Destinos del grupo con su estado de sincronización por menor (RF-027). */
  public Result<List<DestinationView>> listDestinations(
      GuardianId guardianId, FamilyGroupId familyGroupId) {
    return unitOfWork.inTransaction(() -> {
      Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
      if (group.isFailure()) {
        return Result.failure(group.error());
      }
      Instant now = clock.instant();
      return Result.success(
          destinations.findByFamilyGroup(familyGroupId).stream()
              .map(destination -> view(destination, now))
              .toList());
    });
  }

  public Result<DestinationView> getDestination(
      GuardianId guardianId, DestinationId destinationId) {
    return unitOfWork.inTransaction(() ->
        accessibleDestination(guardianId, destinationId)
            .map(destination -> view(destination, clock.instant())));
  }

  // -------------------------------------------------------------------------------------------
  // RF-020 a RF-024, RF-026: alta
  // -------------------------------------------------------------------------------------------

  /**
   * Crea un destino con sus menores y horarios. Un menor que ya tiene 10 destinos activos responde
   * {@code DST-002}; una hora esperada fuera de la ventana, {@code DST-003}.
   */
  public Result<DestinationView> createDestination(
      GuardianId guardianId, FamilyGroupId familyGroupId, DestinationCommand command) {
    Result<ParsedDestination> parsed = parse(command);
    if (parsed.isFailure()) {
      return Result.failure(parsed.error());
    }
    ParsedDestination input = parsed.orElseThrow();
    List<DomainEvent> events = new ArrayList<>();
    Result<DestinationView> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
          if (group.isFailure()) {
            return Result.failure(group.error());
          }
          Result<Void> assignable = requireChildrenOfGroup(input.childIds(), familyGroupId);
          if (assignable.isFailure()) {
            return Result.failure(assignable.error());
          }
          Result<Void> capacity =
              DestinationAssignmentPolicy.checkCapacity(
                  input.childIds(), destinations.countActiveByChild(input.childIds(), null));
          if (capacity.isFailure()) {
            return Result.failure(capacity.error());
          }
          Result<Destination> created =
              Destination.create(
                  familyGroupId,
                  input.name(),
                  input.icon(),
                  input.address(),
                  input.center(),
                  input.radius(),
                  input.timeZone(),
                  input.childIds(),
                  input.schedules(),
                  now);
          if (created.isFailure()) {
            return Result.failure(created.error());
          }
          Destination destination = created.orElseThrow();
          destinations.save(destination);
          publishConfiguration(destination, Set.of());
          watchSessions.materializeFor(destination);
          events.addAll(destination.pullDomainEvents());
          return Result.success(view(destination, now));
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-025: edición, pausa, reanudación y baja
  // -------------------------------------------------------------------------------------------

  /**
   * Reemplaza datos, menores y horarios (PUT). Los horarios anteriores se desactivan para conservar
   * el historial de sesiones. Solo los menores que el destino gana cuentan para el límite, y solo
   * si el destino no está pausado.
   */
  public Result<DestinationView> replaceDestination(
      GuardianId guardianId, DestinationId destinationId, DestinationCommand command) {
    Result<ParsedDestination> parsed = parse(command);
    if (parsed.isFailure()) {
      return Result.failure(parsed.error());
    }
    ParsedDestination input = parsed.orElseThrow();
    List<DomainEvent> events = new ArrayList<>();
    Result<DestinationView> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Result<Destination> found = accessibleDestination(guardianId, destinationId);
          if (found.isFailure()) {
            return Result.failure(found.error());
          }
          Destination destination = found.orElseThrow();
          Result<Void> assignable =
              requireChildrenOfGroup(input.childIds(), destination.familyGroupId());
          if (assignable.isFailure()) {
            return Result.failure(assignable.error());
          }
          Set<ChildId> previousChildren = Set.copyOf(destination.childIds());
          if (destination.status() == DestinationStatus.ACTIVE) {
            Set<ChildId> added = new HashSet<>(input.childIds());
            added.removeAll(previousChildren);
            Result<Void> capacity =
                DestinationAssignmentPolicy.checkCapacity(
                    added, destinations.countActiveByChild(added, destinationId));
            if (capacity.isFailure()) {
              return Result.failure(capacity.error());
            }
          }
          Result<Void> replaced =
              destination.replace(
                  input.name(),
                  input.icon(),
                  input.address(),
                  input.center(),
                  input.radius(),
                  input.timeZone(),
                  input.childIds(),
                  input.schedules(),
                  now);
          if (replaced.isFailure()) {
            return Result.failure(replaced.error());
          }
          destinations.save(destination);
          publishConfiguration(destination, previousChildren);
          watchSessions.replanForDestination(destination);
          events.addAll(destination.pullDomainEvents());
          return Result.success(view(destination, now));
        });
    afterCommit(result, events);
    return result;
  }

  /**
   * Pausa o reanuda el destino (RF-025). Reanudar vuelve a contar para el límite de destinos
   * activos de cada menor ({@code DST-002}). Repetir el estado actual no cambia nada.
   */
  public Result<DestinationView> changeStatus(
      GuardianId guardianId, DestinationId destinationId, String status) {
    Optional<DestinationStatus> target = enumValue(DestinationStatus.class, status);
    if (target.isEmpty()) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("El estado debe ser active o paused"));
    }
    List<DomainEvent> events = new ArrayList<>();
    Result<DestinationView> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Result<Destination> found = accessibleDestination(guardianId, destinationId);
          if (found.isFailure()) {
            return Result.failure(found.error());
          }
          Destination destination = found.orElseThrow();
          if (destination.status() == target.get()) {
            return Result.success(view(destination, now));
          }
          Result<Void> changed;
          if (target.get() == DestinationStatus.ACTIVE) {
            Result<Void> capacity =
                DestinationAssignmentPolicy.checkCapacity(
                    destination.childIds(),
                    destinations.countActiveByChild(destination.childIds(), destinationId));
            if (capacity.isFailure()) {
              return Result.failure(capacity.error());
            }
            changed = destination.resume(now);
          } else {
            changed = destination.pause(now);
          }
          if (changed.isFailure()) {
            return Result.failure(changed.error());
          }
          destinations.save(destination);
          publishConfiguration(destination, Set.of());
          if (destination.isWatchable()) {
            watchSessions.materializeFor(destination);
          } else {
            watchSessions.cancelForDestination(destination);
          }
          events.addAll(destination.pullDomainEvents());
          return Result.success(view(destination, now));
        });
    afterCommit(result, events);
    return result;
  }

  /** Baja lógica del destino (RF-025): deja de vigilarse y sale de las geocercas de sus menores. */
  public Result<Void> removeDestination(GuardianId guardianId, DestinationId destinationId) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Result<Destination> found = accessibleDestination(guardianId, destinationId);
          if (found.isFailure()) {
            return Result.failure(found.error());
          }
          Destination destination = found.orElseThrow();
          destination.remove(clock.instant());
          destinations.save(destination);
          publishConfiguration(destination, destination.childIds());
          watchSessions.cancelForDestination(destination);
          events.addAll(destination.pullDomainEvents());
          return Result.ok();
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-027: sincronización con el dispositivo
  // -------------------------------------------------------------------------------------------

  /**
   * Geocercas del menor para su dispositivo activo (política ChildDevice): destinos vigilables y la
   * versión de configuración que el dispositivo confirma en el latido. Un dispositivo desvinculado
   * responde {@code DEV-002}.
   */
  public Result<DeviceGeofences> deviceGeofences(DeviceId deviceId) {
    return unitOfWork.inTransaction(() -> {
      Optional<Device> device = devices.findById(deviceId).filter(Device::isActive);
      if (device.isEmpty()) {
        return Result.failure(Errors.Device.NOT_PAIRED);
      }
      ChildId childId = device.get().childId();
      Instant now = clock.instant();
      return Result.success(
          new DeviceGeofences(
              syncStore.currentChildVersion(childId),
              destinations.findWatchableByChild(childId).stream()
                  .map(destination -> view(destination, now))
                  .toList()));
    });
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  /**
   * Sube la versión de cada menor afectado: los asignados ahora y los que el destino perdió. Los
   * asignados de un destino no eliminado recuerdan la versión en la que entró en vigor el cambio.
   */
  private void publishConfiguration(Destination destination, Set<ChildId> previousChildren) {
    Set<ChildId> affected = new LinkedHashSet<>(destination.childIds());
    affected.addAll(previousChildren);
    for (ChildId childId : affected) {
      int version = syncStore.bumpChildVersion(childId);
      if (destination.isActive() && destination.isAssignedTo(childId)) {
        syncStore.recordRequiredVersion(destination.id(), childId, version);
      }
    }
  }

  private DestinationView view(Destination destination, Instant now) {
    Map<ChildId, Integer> required = syncStore.requiredVersions(destination.id());
    List<ChildId> childIds =
        destination.childIds().stream().sorted((a, b) -> a.value().compareTo(b.value())).toList();
    List<DestinationView.ChildSyncStatus> syncStatus =
        childIds.stream()
            .map(childId ->
                new DestinationView.ChildSyncStatus(
                    childId,
                    devices
                        .findActiveByChild(childId)
                        .map(device ->
                            device.appliedConfigVersion() >= required.getOrDefault(childId, 0))
                        .orElse(false)))
            .toList();
    return new DestinationView(
        destination.id(),
        destination.familyGroupId(),
        destination.name().value(),
        destination.icon().name().toLowerCase(Locale.ROOT),
        destination.address().orElse(null),
        destination.center().latitude(),
        destination.center().longitude(),
        destination.radius().meters(),
        destination.timeZone().getId(),
        destination.isActive() ? destination.status().name().toLowerCase(Locale.ROOT) : "removed",
        destination.configVersion(),
        childIds,
        destination.activeSchedules().stream()
            .map(schedule -> scheduleView(destination, schedule, now))
            .toList(),
        syncStatus,
        UuidV7.timestampOf(destination.id().value()));
  }

  private static ScheduleView scheduleView(
      Destination destination, DestinationSchedule schedule, Instant now) {
    Optional<SessionWindow> next =
        destination.isWatchable()
            ? ScheduleWindow.occurrencesStartingBetween(
                    schedule, destination.timeZone(), now, now.plus(NEXT_WINDOW_HORIZON))
                .stream()
                .findFirst()
            : Optional.empty();
    LocalDate specificDate = null;
    Set<DayOfWeek> days = null;
    String recurrenceType;
    switch (schedule.recurrence()) {
      case Recurrence.Once once -> {
        recurrenceType = "once";
        specificDate = once.date();
      }
      case Recurrence.Weekly weekly -> {
        recurrenceType = "weekly";
        days = weekly.days();
      }
    }
    return new ScheduleView(
        schedule.id(),
        recurrenceType,
        specificDate,
        days,
        schedule.windowStart(),
        schedule.windowEnd(),
        schedule.expectedArrival().orElse(null),
        schedule.tolerance().minutes(),
        next.map(SessionWindow::startsAt).orElse(null),
        next.map(SessionWindow::endsAt).orElse(null));
  }

  /** Grupo existente ({@code FAM-001}) del que el tutor es miembro activo ({@code FAM-004}). */
  private Result<FamilyGroup> memberGroup(GuardianId guardianId, FamilyGroupId familyGroupId) {
    Optional<FamilyGroup> group = familyGroups.findById(familyGroupId);
    if (group.isEmpty()) {
      return Result.failure(Errors.Family.NOT_FOUND);
    }
    return group.get().requireMember(guardianId).map(ignored -> group.get());
  }

  /** Destino existente ({@code DST-001}) de un grupo del que el tutor es miembro. */
  private Result<Destination> accessibleDestination(
      GuardianId guardianId, DestinationId destinationId) {
    Optional<Destination> destination = destinations.findById(destinationId);
    if (destination.isEmpty()) {
      return Result.failure(Errors.Destination.NOT_FOUND);
    }
    return memberGroup(guardianId, destination.get().familyGroupId())
        .map(ignored -> destination.get());
  }

  /** Cada menor existe, sigue activo y pertenece al grupo del destino. */
  private Result<Void> requireChildrenOfGroup(Set<ChildId> childIds, FamilyGroupId familyGroupId) {
    for (ChildId childId : childIds) {
      boolean belongs =
          children
              .findById(childId)
              .map(Child::familyGroupId)
              .filter(familyGroupId::equals)
              .isPresent();
      if (!belongs) {
        return Result.failure(
            Errors.Validation.INVALID_INPUT.withDescription(
                "Uno de los menores no existe o no pertenece al grupo"));
      }
    }
    return Result.ok();
  }

  private static Result<ParsedDestination> parse(DestinationCommand command) {
    Result<DisplayName> name = DisplayName.of(command.name());
    if (name.isFailure()) {
      return Result.failure(name.error());
    }
    Optional<DestinationIcon> icon = enumValue(DestinationIcon.class, command.icon());
    if (icon.isEmpty()) {
      return invalid("Icono no reconocido");
    }
    String address =
        command.address() == null || command.address().isBlank() ? null : command.address().strip();
    if (address != null && address.length() > MAX_ADDRESS_LENGTH) {
      return invalid("La dirección admite hasta " + MAX_ADDRESS_LENGTH + " caracteres");
    }
    Result<GeoPoint> center = GeoPoint.of(command.latitude(), command.longitude());
    if (center.isFailure()) {
      return Result.failure(center.error());
    }
    Result<Radius> radius =
        command.radiusMeters() == null
            ? Result.success(Radius.DEFAULT)
            : Radius.of(command.radiusMeters());
    if (radius.isFailure()) {
      return Result.failure(radius.error());
    }
    Optional<ZoneId> timeZone = TimeZones.parse(command.timeZoneId());
    if (timeZone.isEmpty()) {
      return invalid("Zona horaria no reconocida; se espera un identificador IANA");
    }
    if (command.childIds() == null || command.childIds().isEmpty()) {
      return invalid("El destino requiere al menos un menor");
    }
    Set<ChildId> childIds = new LinkedHashSet<>();
    for (UUID childId : command.childIds()) {
      childIds.add(new ChildId(childId));
    }
    if (command.schedules() == null || command.schedules().isEmpty()) {
      return invalid("El destino requiere al menos un horario");
    }
    List<DestinationSchedule> schedules = new ArrayList<>();
    for (ScheduleCommand scheduleCommand : command.schedules()) {
      Result<DestinationSchedule> schedule = schedule(scheduleCommand);
      if (schedule.isFailure()) {
        return Result.failure(schedule.error());
      }
      schedules.add(schedule.orElseThrow());
    }
    return Result.success(
        new ParsedDestination(
            name.orElseThrow(),
            icon.get(),
            address,
            center.orElseThrow(),
            radius.orElseThrow(),
            timeZone.get(),
            childIds,
            schedules));
  }

  /**
   * Recurrencia de fecha única ({@code once}, con fecha) o semanal ({@code weekly}, con al menos un
   * día), RF-024; ventana y hora esperada, RF-023.
   */
  private static Result<DestinationSchedule> schedule(ScheduleCommand command) {
    Recurrence recurrence;
    if ("once".equals(command.recurrenceType())) {
      if (command.specificDate() == null
          || (command.daysOfWeek() != null && !command.daysOfWeek().isEmpty())) {
        return invalid("Una recurrencia once requiere la fecha y no admite días de la semana");
      }
      recurrence = new Recurrence.Once(command.specificDate());
    } else if ("weekly".equals(command.recurrenceType())) {
      if (command.daysOfWeek() == null
          || command.daysOfWeek().isEmpty()
          || command.specificDate() != null) {
        return invalid("Una recurrencia weekly requiere al menos un día y no admite fecha");
      }
      recurrence = new Recurrence.Weekly(command.daysOfWeek());
    } else {
      return invalid("La recurrencia debe ser once o weekly");
    }
    if (command.windowStartTime() == null || command.windowEndTime() == null) {
      return invalid("La ventana de vigilancia requiere inicio y fin");
    }
    Result<ToleranceMinutes> tolerance =
        command.toleranceMinutes() == null
            ? Result.success(ToleranceMinutes.DEFAULT)
            : ToleranceMinutes.of(command.toleranceMinutes());
    if (tolerance.isFailure()) {
      return Result.failure(tolerance.error());
    }
    return DestinationSchedule.define(
        recurrence,
        command.windowStartTime(),
        command.windowEndTime(),
        command.expectedArrivalTime(),
        tolerance.orElseThrow());
  }

  private static <E extends Enum<E>> Optional<E> enumValue(Class<E> type, @Nullable String value) {
    if (value == null) {
      return Optional.empty();
    }
    try {
      return Optional.of(Enum.valueOf(type, value.toUpperCase(Locale.ROOT)));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  private static <T> Result<T> invalid(String description) {
    return Result.failure(Errors.Validation.INVALID_INPUT.withDescription(description));
  }

  private void afterCommit(Result<?> result, List<DomainEvent> events) {
    if (result.isSuccess() && !events.isEmpty()) {
      eventPublisher.publish(List.copyOf(events));
    }
  }

  private record ParsedDestination(
      DisplayName name,
      DestinationIcon icon,
      @Nullable String address,
      GeoPoint center,
      Radius radius,
      ZoneId timeZone,
      Set<ChildId> childIds,
      List<DestinationSchedule> schedules) {}
}
