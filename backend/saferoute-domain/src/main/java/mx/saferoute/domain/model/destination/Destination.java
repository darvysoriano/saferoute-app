package mx.saferoute.domain.model.destination;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;

/**
 * Agregado Destination: geocerca circular con horarios. Cada cambio incrementa {@code
 * configVersion}, que el dispositivo confirma para saber si está sincronizado (RF-027). El límite
 * de destinos activos por menor cruza agregados y lo aplica DestinationAssignmentPolicy.
 */
public final class Destination extends AggregateRoot<DestinationId> {

  private final DestinationId id;
  private final FamilyGroupId familyGroupId;
  private DisplayName name;
  private DestinationIcon icon;
  private @Nullable String address;
  private GeoPoint center;
  private Radius radius;
  private ZoneId timeZone;
  private DestinationStatus status;
  private int configVersion;
  private boolean isActive;
  private final Set<ChildId> childIds;
  private final List<DestinationSchedule> schedules;

  private Destination(
      DestinationId id,
      FamilyGroupId familyGroupId,
      DisplayName name,
      DestinationIcon icon,
      @Nullable String address,
      GeoPoint center,
      Radius radius,
      ZoneId timeZone,
      DestinationStatus status,
      int configVersion,
      boolean isActive,
      Set<ChildId> childIds,
      List<DestinationSchedule> schedules) {
    this.id = Objects.requireNonNull(id, "id");
    this.familyGroupId = Objects.requireNonNull(familyGroupId, "familyGroupId");
    this.name = Objects.requireNonNull(name, "name");
    this.icon = Objects.requireNonNull(icon, "icon");
    this.address = address;
    this.center = Objects.requireNonNull(center, "center");
    this.radius = Objects.requireNonNull(radius, "radius");
    this.timeZone = Objects.requireNonNull(timeZone, "timeZone");
    this.status = Objects.requireNonNull(status, "status");
    this.configVersion = configVersion;
    this.isActive = isActive;
    this.childIds = new HashSet<>(childIds);
    this.schedules = new ArrayList<>(schedules);
  }

  /** Crea un destino con al menos un menor y un horario (RF-020 a RF-024). */
  public static Result<Destination> create(
      FamilyGroupId familyGroupId,
      DisplayName name,
      DestinationIcon icon,
      @Nullable String address,
      GeoPoint center,
      Radius radius,
      ZoneId timeZone,
      Set<ChildId> childIds,
      List<DestinationSchedule> schedules,
      Instant now) {
    Result<Void> composition = validateComposition(childIds, schedules);
    if (composition.isFailure()) {
      return Result.failure(composition.error());
    }
    Destination destination =
        new Destination(
            DestinationId.newId(),
            familyGroupId,
            name,
            icon,
            address,
            center,
            radius,
            timeZone,
            DestinationStatus.ACTIVE,
            1,
            true,
            childIds,
            schedules);
    destination.raise(
        new DestinationCreated(
            destination.id, familyGroupId, Set.copyOf(childIds), destination.configVersion, now));
    return Result.success(destination);
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static Destination rehydrate(
      DestinationId id,
      FamilyGroupId familyGroupId,
      DisplayName name,
      DestinationIcon icon,
      @Nullable String address,
      GeoPoint center,
      Radius radius,
      ZoneId timeZone,
      DestinationStatus status,
      int configVersion,
      boolean isActive,
      Set<ChildId> childIds,
      List<DestinationSchedule> schedules) {
    return new Destination(
        id,
        familyGroupId,
        name,
        icon,
        address,
        center,
        radius,
        timeZone,
        status,
        configVersion,
        isActive,
        childIds,
        schedules);
  }

  /**
   * Reemplaza datos, menores y horarios (RF-025). Los horarios anteriores se desactivan, no se
   * borran, para conservar el historial de sesiones.
   */
  public Result<Void> replace(
      DisplayName newName,
      DestinationIcon newIcon,
      @Nullable String newAddress,
      GeoPoint newCenter,
      Radius newRadius,
      ZoneId newTimeZone,
      Set<ChildId> newChildIds,
      List<DestinationSchedule> newSchedules,
      Instant now) {
    if (!isActive) {
      return Result.failure(Errors.Destination.NOT_FOUND);
    }
    Result<Void> composition = validateComposition(newChildIds, newSchedules);
    if (composition.isFailure()) {
      return composition;
    }
    Set<ChildId> affected = new HashSet<>(childIds);
    affected.addAll(newChildIds);

    name = Objects.requireNonNull(newName, "newName");
    icon = Objects.requireNonNull(newIcon, "newIcon");
    address = newAddress;
    center = Objects.requireNonNull(newCenter, "newCenter");
    radius = Objects.requireNonNull(newRadius, "newRadius");
    timeZone = Objects.requireNonNull(newTimeZone, "newTimeZone");
    childIds.clear();
    childIds.addAll(newChildIds);
    schedules.forEach(DestinationSchedule::deactivate);
    schedules.addAll(newSchedules);
    configVersion++;
    raise(new DestinationConfigurationChanged(id, Set.copyOf(affected), configVersion, now));
    return Result.ok();
  }

  public Result<Void> pause(Instant now) {
    if (!isActive) {
      return Result.failure(Errors.Destination.NOT_FOUND);
    }
    if (status != DestinationStatus.PAUSED) {
      status = DestinationStatus.PAUSED;
      configVersion++;
      raise(new DestinationPaused(id, configVersion, now));
    }
    return Result.ok();
  }

  public Result<Void> resume(Instant now) {
    if (!isActive) {
      return Result.failure(Errors.Destination.NOT_FOUND);
    }
    if (status != DestinationStatus.ACTIVE) {
      status = DestinationStatus.ACTIVE;
      configVersion++;
      raise(new DestinationResumed(id, configVersion, now));
    }
    return Result.ok();
  }

  /** Baja lógica del destino. */
  public void remove(Instant now) {
    if (isActive) {
      isActive = false;
      configVersion++;
      raise(new DestinationRemoved(id, Set.copyOf(childIds), now));
    }
  }

  /** El destino genera sesiones de vigilancia: activo y no pausado. */
  public boolean isWatchable() {
    return isActive && status == DestinationStatus.ACTIVE;
  }

  public boolean isAssignedTo(ChildId childId) {
    return childIds.contains(childId);
  }

  public List<DestinationSchedule> activeSchedules() {
    return schedules.stream().filter(DestinationSchedule::isActive).toList();
  }

  public Optional<DestinationSchedule> findSchedule(DestinationScheduleId scheduleId) {
    return schedules.stream().filter(schedule -> schedule.id().equals(scheduleId)).findFirst();
  }

  private static Result<Void> validateComposition(
      Set<ChildId> childIds, List<DestinationSchedule> schedules) {
    if (childIds.isEmpty()) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("El destino requiere al menos un menor"));
    }
    if (schedules.isEmpty()) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "El destino requiere al menos un horario"));
    }
    return Result.ok();
  }

  @Override
  public DestinationId id() {
    return id;
  }

  public FamilyGroupId familyGroupId() {
    return familyGroupId;
  }

  public DisplayName name() {
    return name;
  }

  public DestinationIcon icon() {
    return icon;
  }

  public Optional<String> address() {
    return Optional.ofNullable(address);
  }

  public GeoPoint center() {
    return center;
  }

  public Radius radius() {
    return radius;
  }

  public ZoneId timeZone() {
    return timeZone;
  }

  public DestinationStatus status() {
    return status;
  }

  public int configVersion() {
    return configVersion;
  }

  public boolean isActive() {
    return isActive;
  }

  public Set<ChildId> childIds() {
    return Set.copyOf(childIds);
  }

  public List<DestinationSchedule> schedules() {
    return List.copyOf(schedules);
  }
}
