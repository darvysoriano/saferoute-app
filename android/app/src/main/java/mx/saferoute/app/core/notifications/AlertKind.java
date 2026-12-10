package mx.saferoute.app.core.notifications;

import org.jspecify.annotations.Nullable;

/**
 * Tipos de aviso que llegan por FCM (SDD §10.2) con su canal por defecto y su texto. Los nombres
 * del menor y del destino salen de la caché local: el mensaje FCM no los trae (RNF-PRI-07).
 *
 * <p>Equivalencias con el pedido original: ArrivalNotification = {@link #ARRIVAL} y {@link
 * #LATE_ARRIVAL}; DepartureNotification = {@link #DEPARTURE}; ReEntryNotification = {@link
 * #RETURN}; NoArrivalNotification = {@link #NO_ARRIVAL}; BatteryLowNotification = {@link
 * #BATTERY_LOW}; ConnectivityLostNotification = {@link #DEVICE_OFFLINE} y {@link
 * #DEVICE_RECONNECTED}.
 */
public enum AlertKind {
  ARRIVAL(AlertChannel.INFO, "%1$s llegó a %2$s", "Llegada al destino"),
  LATE_ARRIVAL(AlertChannel.WARNING, "%1$s llegó a %2$s con retraso", "Llegada con retraso"),
  DEPARTURE(AlertChannel.CRITICAL, "%1$s salió de %2$s", "Salida del destino"),
  RETURN(AlertChannel.INFO, "%1$s regresó a %2$s", "Regreso al destino"),
  NO_ARRIVAL(AlertChannel.CRITICAL, "%1$s no ha llegado a %2$s", "Sin llegada al destino"),
  PERMISSION_REVOKED(
      AlertChannel.CRITICAL,
      "SafeRoute no puede ver la ubicación de %1$s",
      "Permiso de ubicación retirado"),
  DEVICE_OFFLINE(AlertChannel.WARNING, "El teléfono de %1$s no responde", "Teléfono sin respuesta"),
  DEVICE_RECONNECTED(
      AlertChannel.INFO, "El teléfono de %1$s volvió a conectarse", "Teléfono reconectado"),
  BATTERY_LOW(AlertChannel.INFO, "Batería baja en el teléfono de %1$s", "Batería baja");

  private final AlertChannel defaultChannel;
  private final String titleTemplate;
  private final String genericTitle;

  AlertKind(AlertChannel defaultChannel, String titleTemplate, String genericTitle) {
    this.defaultChannel = defaultChannel;
    this.titleTemplate = titleTemplate;
    this.genericTitle = genericTitle;
  }

  /** Tipo del mensaje, o nulo si la app no lo conoce (versión anterior a la del servidor). */
  public static @Nullable AlertKind from(@Nullable String type) {
    if (type == null) {
      return null;
    }
    try {
      return valueOf(type);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  /**
   * Canal según el tipo y la prioridad que resolvió el servidor con las preferencias del tutor
   * (RF-054): un aviso marcado como prioritario va a CRITICAL; uno crítico al que el tutor quitó la
   * prioridad baja a WARNING.
   */
  public AlertChannel channelFor(boolean isHighPriority) {
    if (isHighPriority) {
      return AlertChannel.CRITICAL;
    }
    return defaultChannel == AlertChannel.CRITICAL ? AlertChannel.WARNING : defaultChannel;
  }

  public AlertChannel defaultChannel() {
    return defaultChannel;
  }

  String titleTemplate() {
    return titleTemplate;
  }

  String genericTitle() {
    return genericTitle;
  }
}
