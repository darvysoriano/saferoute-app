package mx.saferoute.app.feature.childmode.data;

/**
 * Estado de los permisos del teléfono del menor (RF-017): ubicación aproximada o precisa, en
 * segundo plano («Permitir siempre»), notificaciones y exclusión de la optimización de batería.
 */
public record PermissionSnapshot(
    boolean hasCoarseLocation,
    boolean hasPreciseLocation,
    boolean hasBackgroundLocation,
    boolean hasNotifications,
    boolean isBatteryOptimizationExempt) {

  /** Valor del latido (SDD §7.8): always, while_in_use o denied. */
  public String locationPermission() {
    if (!hasCoarseLocation && !hasPreciseLocation) {
      return "denied";
    }
    return hasBackgroundLocation ? "always" : "while_in_use";
  }
}
