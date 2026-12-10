package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.GeofenceSyncStore;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.device.BatteryLevel;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.device.DeviceStatusReport;
import mx.saferoute.domain.model.device.LocationPermission;

/**
 * Casos de uso del dispositivo del menor sobre su propio estado (SDD §7.8, política ChildDevice).
 * El latido confirma la versión de configuración de geocercas aplicada (RF-027) y actualiza
 * permisos y batería, de donde salen las alertas de permiso revocado y batería baja (RF-040,
 * RF-042); un dispositivo desvinculado responde {@code DEV-002}.
 */
public final class DeviceService {

  private final DeviceRepository devices;
  private final GeofenceSyncStore syncStore;
  private final SafetyEventService safetyEvents;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public DeviceService(
      DeviceRepository devices,
      GeofenceSyncStore syncStore,
      SafetyEventService safetyEvents,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.devices = Objects.requireNonNull(devices, "devices");
    this.syncStore = Objects.requireNonNull(syncStore, "syncStore");
    this.safetyEvents = Objects.requireNonNull(safetyEvents, "safetyEvents");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Aplica el latido y devuelve la versión de configuración vigente del menor: si es mayor que la
   * aplicada, el dispositivo debe volver a pedir sus geocercas.
   */
  /**
   * Token FCM del teléfono del menor (PUT /device/push-token, SDD §7.8): lo necesita la
   * verificación cada 20 minutos (RF-044) para pedirle su ubicación. Se llama al vincular y en cada
   * renovación del token.
   */
  public Result<Void> updatePushToken(DeviceId deviceId, String token) {
    if (token == null
        || token.isBlank()
        || token.length() > 500
        || token.chars().anyMatch(Character::isWhitespace)) {
      return Result.failure(Errors.Notification.INVALID_PUSH_TOKEN);
    }
    return unitOfWork.inTransaction(() -> {
      Optional<Device> device = devices.findById(deviceId).filter(Device::isActive);
      if (device.isEmpty()) {
        return Result.failure(Errors.Device.NOT_PAIRED);
      }
      device.get().updatePushToken(token);
      device.get().markSeen(clock.instant());
      devices.save(device.get());
      return Result.ok();
    });
  }

  public Result<Integer> reportStatus(DeviceId deviceId, DeviceStatusCommand command) {
    Optional<LocationPermission> permission = locationPermission(command.locationPermission());
    if (permission.isEmpty()) {
      return invalid("El permiso de ubicación debe ser always, while_in_use o denied");
    }
    Integer battery = command.batteryLevel();
    if (battery != null && (battery < 0 || battery > 100)) {
      return invalid("La batería debe estar entre 0 y 100");
    }
    if (command.appliedConfigVersion() < 0) {
      return invalid("La versión de configuración no puede ser negativa");
    }
    List<DomainEvent> events = new ArrayList<>();
    Result<Integer> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Optional<Device> device = devices.findById(deviceId);
          if (device.isEmpty()) {
            return Result.failure(Errors.Device.NOT_PAIRED);
          }
          Result<Void> applied =
              device
                  .get()
                  .applyStatus(
                      new DeviceStatusReport(
                          permission.get(),
                          command.isPreciseLocation(),
                          command.isBatteryOptimizationExempt(),
                          battery == null ? null : new BatteryLevel(battery),
                          command.appliedConfigVersion(),
                          now));
          if (applied.isFailure()) {
            return Result.failure(applied.error());
          }
          devices.save(device.get());
          events.addAll(
              safetyEvents.recordDeviceStatus(device.get(), device.get().pullDomainEvents(), now));
          return Result.success(syncStore.currentChildVersion(device.get().childId()));
        });
    if (result.isSuccess() && !events.isEmpty()) {
      eventPublisher.publish(List.copyOf(events));
    }
    return result;
  }

  private static Optional<LocationPermission> locationPermission(String value) {
    if (value == null) {
      return Optional.empty();
    }
    try {
      return Optional.of(LocationPermission.valueOf(value.toUpperCase(Locale.ROOT)));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  private static <T> Result<T> invalid(String description) {
    return Result.failure(Errors.Validation.INVALID_INPUT.withDescription(description));
  }
}
