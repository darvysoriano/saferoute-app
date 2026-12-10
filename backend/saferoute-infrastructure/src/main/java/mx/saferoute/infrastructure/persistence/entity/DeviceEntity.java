package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Fila de la tabla device; is_active en falso con unpaired_at marca un dispositivo desvinculado.
 */
@Entity
@Table(name = "device")
public class DeviceEntity {

  @Id
  @Column(name = "device_id", nullable = false, updatable = false)
  private UUID deviceId;

  @Column(name = "child_id", nullable = false, updatable = false)
  private UUID childId;

  @Column(name = "manufacturer", nullable = false)
  private String manufacturer;

  @Column(name = "model", nullable = false)
  private String model;

  @Column(name = "os_version", nullable = false)
  private String osVersion;

  @Column(name = "app_version", nullable = false)
  private String appVersion;

  @Column(name = "push_token")
  private @Nullable String pushToken;

  @Column(name = "location_permission", nullable = false)
  private String locationPermission;

  @Column(name = "is_precise_location", nullable = false)
  private boolean isPreciseLocation;

  @Column(name = "is_battery_optimization_exempt", nullable = false)
  private boolean isBatteryOptimizationExempt;

  @Column(name = "pairing_status", nullable = false)
  private String pairingStatus;

  @Column(name = "battery_level")
  private @Nullable Short batteryLevel;

  @Column(name = "applied_config_version", nullable = false)
  private int appliedConfigVersion;

  @Column(name = "last_seen_at")
  private @Nullable Instant lastSeenAt;

  @Column(name = "paired_at", nullable = false, updatable = false)
  private Instant pairedAt;

  @Column(name = "unpaired_at")
  private @Nullable Instant unpairedAt;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getDeviceId() {
    return deviceId;
  }

  public void setDeviceId(UUID deviceId) {
    this.deviceId = deviceId;
  }

  public UUID getChildId() {
    return childId;
  }

  public void setChildId(UUID childId) {
    this.childId = childId;
  }

  public String getManufacturer() {
    return manufacturer;
  }

  public void setManufacturer(String manufacturer) {
    this.manufacturer = manufacturer;
  }

  public String getModel() {
    return model;
  }

  public void setModel(String model) {
    this.model = model;
  }

  public String getOsVersion() {
    return osVersion;
  }

  public void setOsVersion(String osVersion) {
    this.osVersion = osVersion;
  }

  public String getAppVersion() {
    return appVersion;
  }

  public void setAppVersion(String appVersion) {
    this.appVersion = appVersion;
  }

  public @Nullable String getPushToken() {
    return pushToken;
  }

  public void setPushToken(@Nullable String pushToken) {
    this.pushToken = pushToken;
  }

  public String getLocationPermission() {
    return locationPermission;
  }

  public void setLocationPermission(String locationPermission) {
    this.locationPermission = locationPermission;
  }

  public boolean isPreciseLocation() {
    return isPreciseLocation;
  }

  public void setIsPreciseLocation(boolean isPreciseLocation) {
    this.isPreciseLocation = isPreciseLocation;
  }

  public boolean isBatteryOptimizationExempt() {
    return isBatteryOptimizationExempt;
  }

  public void setIsBatteryOptimizationExempt(boolean isBatteryOptimizationExempt) {
    this.isBatteryOptimizationExempt = isBatteryOptimizationExempt;
  }

  public String getPairingStatus() {
    return pairingStatus;
  }

  public void setPairingStatus(String pairingStatus) {
    this.pairingStatus = pairingStatus;
  }

  public @Nullable Short getBatteryLevel() {
    return batteryLevel;
  }

  public void setBatteryLevel(@Nullable Short batteryLevel) {
    this.batteryLevel = batteryLevel;
  }

  public int getAppliedConfigVersion() {
    return appliedConfigVersion;
  }

  public void setAppliedConfigVersion(int appliedConfigVersion) {
    this.appliedConfigVersion = appliedConfigVersion;
  }

  public @Nullable Instant getLastSeenAt() {
    return lastSeenAt;
  }

  public void setLastSeenAt(@Nullable Instant lastSeenAt) {
    this.lastSeenAt = lastSeenAt;
  }

  public Instant getPairedAt() {
    return pairedAt;
  }

  public void setPairedAt(Instant pairedAt) {
    this.pairedAt = pairedAt;
  }

  public @Nullable Instant getUnpairedAt() {
    return unpairedAt;
  }

  public void setUnpairedAt(@Nullable Instant unpairedAt) {
    this.unpairedAt = unpairedAt;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
