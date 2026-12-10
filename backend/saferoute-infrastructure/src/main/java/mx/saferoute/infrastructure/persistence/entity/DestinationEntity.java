package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla destination; version da bloqueo optimista entre ediciones simultáneas. */
@Entity
@Table(name = "destination")
public class DestinationEntity {

  @Id
  @Column(name = "destination_id", nullable = false, updatable = false)
  private UUID destinationId;

  @Column(name = "family_group_id", nullable = false, updatable = false)
  private UUID familyGroupId;

  @Column(name = "name", nullable = false)
  private String name;

  @Column(name = "icon", nullable = false)
  private String icon;

  @Column(name = "address")
  private @Nullable String address;

  @Column(name = "latitude", nullable = false, precision = 9, scale = 6)
  private BigDecimal latitude;

  @Column(name = "longitude", nullable = false, precision = 9, scale = 6)
  private BigDecimal longitude;

  @Column(name = "radius_meters", nullable = false)
  private int radiusMeters;

  @Column(name = "time_zone_id", nullable = false)
  private String timeZoneId;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "config_version", nullable = false)
  private int configVersion;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getDestinationId() {
    return destinationId;
  }

  public void setDestinationId(UUID destinationId) {
    this.destinationId = destinationId;
  }

  public UUID getFamilyGroupId() {
    return familyGroupId;
  }

  public void setFamilyGroupId(UUID familyGroupId) {
    this.familyGroupId = familyGroupId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getIcon() {
    return icon;
  }

  public void setIcon(String icon) {
    this.icon = icon;
  }

  public @Nullable String getAddress() {
    return address;
  }

  public void setAddress(@Nullable String address) {
    this.address = address;
  }

  public BigDecimal getLatitude() {
    return latitude;
  }

  public void setLatitude(BigDecimal latitude) {
    this.latitude = latitude;
  }

  public BigDecimal getLongitude() {
    return longitude;
  }

  public void setLongitude(BigDecimal longitude) {
    this.longitude = longitude;
  }

  public int getRadiusMeters() {
    return radiusMeters;
  }

  public void setRadiusMeters(int radiusMeters) {
    this.radiusMeters = radiusMeters;
  }

  public String getTimeZoneId() {
    return timeZoneId;
  }

  public void setTimeZoneId(String timeZoneId) {
    this.timeZoneId = timeZoneId;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public int getConfigVersion() {
    return configVersion;
  }

  public void setConfigVersion(int configVersion) {
    this.configVersion = configVersion;
  }

  public long getVersion() {
    return version;
  }

  public void setVersion(long version) {
    this.version = version;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
