package mx.saferoute.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * Latido del dispositivo (SDD §7.8): permisos, batería y versión de configuración aplicada.
 *
 * @param locationPermission always, while_in_use o denied
 */
public record DeviceStatusCommand(
    String locationPermission,
    boolean isPreciseLocation,
    boolean isBatteryOptimizationExempt,
    @Nullable Integer batteryLevel,
    int appliedConfigVersion) {}
