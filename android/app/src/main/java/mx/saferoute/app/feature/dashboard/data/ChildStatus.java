package mx.saferoute.app.feature.dashboard.data;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Tarjeta de un menor en el panel (RF-043, RF-055). */
public record ChildStatus(
    String childId,
    String displayName,
    ChildState state,
    @Nullable String currentDestinationId,
    @Nullable String nextDestinationId,
    @Nullable Instant nextWindowStartsAt,
    @Nullable DeviceState device) {

  /** Estado del dispositivo vinculado (RF-043). */
  public record DeviceState(
      String locationPermission,
      boolean isPreciseLocation,
      boolean isBatteryOptimizationExempt,
      String pairingStatus,
      @Nullable Integer batteryLevel,
      @Nullable Instant lastSeenAt) {

    public static final int LOW_BATTERY = 15;

    /** El seguimiento no es fiable: falta permiso, precisión o exención de batería (RF-043). */
    public boolean needsAttention() {
      return !"always".equals(locationPermission)
          || !isPreciseLocation
          || !isBatteryOptimizationExempt
          || isBatteryLow();
    }

    public boolean isBatteryLow() {
      return batteryLevel != null && batteryLevel <= LOW_BATTERY;
    }
  }
}
