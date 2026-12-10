package mx.saferoute.domain.model.device;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Estado reportado por el dispositivo en un latido o un cambio de permisos. */
public record DeviceStatusReport(
    LocationPermission locationPermission,
    boolean isPreciseLocation,
    boolean isBatteryOptimizationExempt,
    @Nullable BatteryLevel batteryLevel,
    int appliedConfigVersion,
    Instant reportedAt) {

  public DeviceStatusReport {
    Objects.requireNonNull(locationPermission, "locationPermission");
    Objects.requireNonNull(reportedAt, "reportedAt");
    if (appliedConfigVersion < 0) {
      throw new IllegalArgumentException("Versión de configuración negativa");
    }
  }
}
