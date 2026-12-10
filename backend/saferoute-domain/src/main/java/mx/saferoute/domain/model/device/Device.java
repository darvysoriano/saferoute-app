package mx.saferoute.domain.model.device;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.ChildId;
import org.jspecify.annotations.Nullable;

/**
 * Agregado Device. Es un agregado aparte de Child porque sus latidos son frecuentes y no deben
 * bloquear al menor. La regla "un dispositivo activo por menor" (RF-016) la aplica
 * DevicePairingService y la garantiza la base con uq_device_child_id_active.
 */
public final class Device extends AggregateRoot<DeviceId> {

  private final DeviceId id;
  private final ChildId childId;
  private DeviceInfo info;
  private @Nullable String pushToken;
  private LocationPermission locationPermission;
  private boolean isPreciseLocation;
  private boolean isBatteryOptimizationExempt;
  private @Nullable BatteryLevel batteryLevel;
  private int appliedConfigVersion;
  private @Nullable Instant lastSeenAt;
  private final Instant pairedAt;
  private @Nullable Instant unpairedAt;

  private Device(
      DeviceId id,
      ChildId childId,
      DeviceInfo info,
      @Nullable String pushToken,
      LocationPermission locationPermission,
      boolean isPreciseLocation,
      boolean isBatteryOptimizationExempt,
      @Nullable BatteryLevel batteryLevel,
      int appliedConfigVersion,
      @Nullable Instant lastSeenAt,
      Instant pairedAt,
      @Nullable Instant unpairedAt) {
    this.id = Objects.requireNonNull(id, "id");
    this.childId = Objects.requireNonNull(childId, "childId");
    this.info = Objects.requireNonNull(info, "info");
    this.pushToken = pushToken;
    this.locationPermission = Objects.requireNonNull(locationPermission, "locationPermission");
    this.isPreciseLocation = isPreciseLocation;
    this.isBatteryOptimizationExempt = isBatteryOptimizationExempt;
    this.batteryLevel = batteryLevel;
    this.appliedConfigVersion = appliedConfigVersion;
    this.lastSeenAt = lastSeenAt;
    this.pairedAt = Objects.requireNonNull(pairedAt, "pairedAt");
    this.unpairedAt = unpairedAt;
  }

  /**
   * Vincula un dispositivo nuevo. Sin Google Play Services no hay geocercas ni push: DEV-004
   * (R-15). Los permisos empiezan denegados hasta el primer reporte.
   */
  public static Result<Device> pair(
      ChildId childId,
      DeviceInfo info,
      @Nullable String pushToken,
      boolean hasGooglePlayServices,
      Instant now) {
    if (!hasGooglePlayServices) {
      return Result.failure(Errors.Device.GOOGLE_PLAY_SERVICES_REQUIRED);
    }
    Device device =
        new Device(
            DeviceId.newId(),
            childId,
            info,
            pushToken,
            LocationPermission.DENIED,
            false,
            false,
            null,
            0,
            now,
            now,
            null);
    device.raise(new DevicePaired(device.id, childId, now));
    return Result.success(device);
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static Device rehydrate(
      DeviceId id,
      ChildId childId,
      DeviceInfo info,
      @Nullable String pushToken,
      LocationPermission locationPermission,
      boolean isPreciseLocation,
      boolean isBatteryOptimizationExempt,
      @Nullable BatteryLevel batteryLevel,
      int appliedConfigVersion,
      @Nullable Instant lastSeenAt,
      Instant pairedAt,
      @Nullable Instant unpairedAt) {
    return new Device(
        id,
        childId,
        info,
        pushToken,
        locationPermission,
        isPreciseLocation,
        isBatteryOptimizationExempt,
        batteryLevel,
        appliedConfigVersion,
        lastSeenAt,
        pairedAt,
        unpairedAt);
  }

  /**
   * Aplica un reporte de estado. Detecta la pérdida del permiso "todo el tiempo" (RF-040) y el
   * cruce del umbral de batería baja (RF-042); el reporte cuenta como contacto del dispositivo.
   */
  public Result<Void> applyStatus(DeviceStatusReport report) {
    if (!isActive()) {
      return Result.failure(Errors.Device.NOT_PAIRED);
    }
    boolean wasAlways = locationPermission == LocationPermission.ALWAYS;
    boolean wasLow = batteryLevel != null && batteryLevel.isLow();

    locationPermission = report.locationPermission();
    isPreciseLocation = report.isPreciseLocation();
    isBatteryOptimizationExempt = report.isBatteryOptimizationExempt();
    batteryLevel = report.batteryLevel();
    appliedConfigVersion = report.appliedConfigVersion();
    markSeen(report.reportedAt());

    if (wasAlways && locationPermission != LocationPermission.ALWAYS) {
      raise(
          new DeviceLocationPermissionRevoked(
              id, childId, locationPermission, report.reportedAt()));
    }
    BatteryLevel currentBattery = batteryLevel;
    if (!wasLow && currentBattery != null && currentBattery.isLow()) {
      raise(new DeviceBatteryLowReported(id, childId, currentBattery, report.reportedAt()));
    }
    return Result.ok();
  }

  /** Registra cualquier contacto del dispositivo (evento, ubicación o latido). */
  public void markSeen(Instant seenAt) {
    if (lastSeenAt == null || seenAt.isAfter(lastSeenAt)) {
      lastSeenAt = seenAt;
    }
  }

  public void updatePushToken(@Nullable String newPushToken) {
    pushToken = newPushToken;
  }

  public void updateInfo(DeviceInfo newInfo) {
    info = Objects.requireNonNull(newInfo, "newInfo");
  }

  public void unpair(Instant now) {
    if (isActive()) {
      unpairedAt = now;
      raise(new DeviceUnpaired(id, childId, now));
    }
  }

  /** Vinculación completa: ubicación "todo el tiempo" y precisa (RF-017). */
  public PairingStatus pairingStatus() {
    return locationPermission == LocationPermission.ALWAYS && isPreciseLocation
        ? PairingStatus.COMPLETE
        : PairingStatus.INCOMPLETE;
  }

  /** Sin contacto desde hace más de {@code threshold} (RF-041). */
  public boolean isSilentAt(Instant now, Duration threshold) {
    return lastSeenAt == null || Duration.between(lastSeenAt, now).compareTo(threshold) > 0;
  }

  public boolean isActive() {
    return unpairedAt == null;
  }

  @Override
  public DeviceId id() {
    return id;
  }

  public ChildId childId() {
    return childId;
  }

  public DeviceInfo info() {
    return info;
  }

  public Optional<String> pushToken() {
    return Optional.ofNullable(pushToken);
  }

  public LocationPermission locationPermission() {
    return locationPermission;
  }

  public boolean isPreciseLocation() {
    return isPreciseLocation;
  }

  public boolean isBatteryOptimizationExempt() {
    return isBatteryOptimizationExempt;
  }

  public Optional<BatteryLevel> batteryLevel() {
    return Optional.ofNullable(batteryLevel);
  }

  public int appliedConfigVersion() {
    return appliedConfigVersion;
  }

  public Optional<Instant> lastSeenAt() {
    return Optional.ofNullable(lastSeenAt);
  }

  public Instant pairedAt() {
    return pairedAt;
  }

  public Optional<Instant> unpairedAt() {
    return Optional.ofNullable(unpairedAt);
  }
}
