package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.util.Locale;
import java.util.Optional;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.device.BatteryLevel;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.device.DeviceInfo;
import mx.saferoute.domain.model.device.LocationPermission;
import mx.saferoute.infrastructure.persistence.entity.DeviceEntity;

/** Agregado Device sobre la tabla device. */
public final class JpaDeviceRepository implements DeviceRepository {

  private final EntityManager entityManager;

  public JpaDeviceRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<Device> findById(DeviceId deviceId) {
    return Optional.ofNullable(entityManager.find(DeviceEntity.class, deviceId.value()))
        .map(JpaDeviceRepository::toDomain);
  }

  @Override
  public Optional<Device> findActiveByChild(ChildId childId) {
    return entityManager
        .createQuery(
            "SELECT d FROM DeviceEntity d WHERE d.childId = :childId AND d.isActive = true",
            DeviceEntity.class)
        .setParameter("childId", childId.value())
        .getResultList()
        .stream()
        .findFirst()
        .map(JpaDeviceRepository::toDomain);
  }

  @Override
  public void save(Device device) {
    DeviceEntity entity = entityManager.find(DeviceEntity.class, device.id().value());
    boolean isNew = entity == null;
    if (isNew) {
      entity = new DeviceEntity();
      entity.setDeviceId(device.id().value());
      entity.setChildId(device.childId().value());
      entity.setPairedAt(device.pairedAt());
    }
    entity.setManufacturer(device.info().manufacturer());
    entity.setModel(device.info().model());
    entity.setOsVersion(device.info().osVersion());
    entity.setAppVersion(device.info().appVersion());
    entity.setPushToken(device.pushToken().orElse(null));
    entity.setLocationPermission(device.locationPermission().name().toLowerCase(Locale.ROOT));
    entity.setIsPreciseLocation(device.isPreciseLocation());
    entity.setIsBatteryOptimizationExempt(device.isBatteryOptimizationExempt());
    entity.setPairingStatus(device.pairingStatus().name().toLowerCase(Locale.ROOT));
    entity.setBatteryLevel(
        device.batteryLevel().map(level -> (short) level.percent()).orElse(null));
    entity.setAppliedConfigVersion(device.appliedConfigVersion());
    entity.setLastSeenAt(device.lastSeenAt().orElse(null));
    entity.setUnpairedAt(device.unpairedAt().orElse(null));
    entity.setIsActive(device.isActive());
    if (isNew) {
      entityManager.persist(entity);
    }
    // Hibernate ejecuta las altas antes que las modificaciones al hacer flush; sin aplicar ya la
    // desvinculación del anterior, el alta del nuevo violaría uq_device_child_id_active.
    entityManager.flush();
  }

  private static Device toDomain(DeviceEntity entity) {
    Short battery = entity.getBatteryLevel();
    return Device.rehydrate(
        new DeviceId(entity.getDeviceId()),
        new ChildId(entity.getChildId()),
        new DeviceInfo(
            entity.getManufacturer(),
            entity.getModel(),
            entity.getOsVersion(),
            entity.getAppVersion()),
        entity.getPushToken(),
        LocationPermission.valueOf(entity.getLocationPermission().toUpperCase(Locale.ROOT)),
        entity.isPreciseLocation(),
        entity.isBatteryOptimizationExempt(),
        battery == null ? null : new BatteryLevel(battery),
        entity.getAppliedConfigVersion(),
        entity.getLastSeenAt(),
        entity.getPairedAt(),
        entity.getUnpairedAt());
  }
}
