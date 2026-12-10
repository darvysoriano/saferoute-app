package mx.saferoute.application.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import org.jspecify.annotations.Nullable;

/**
 * Panel del grupo (pantalla Inicio, SDD §5.4): una tarjeta por menor con su estado y el de su
 * dispositivo (RF-043) y el resumen de eventos del día (RF-055).
 */
public record DashboardView(
    LocalDate date, ZoneId timeZone, List<ChildCard> children, Map<SafetyEventType, Long> today) {

  public DashboardView {
    children = List.copyOf(children);
    today = Map.copyOf(today);
  }

  /** Estado del menor según su sesión abierta y su dispositivo. */
  public enum ChildStatus {
    /** Presente en un destino con la ventana abierta. */
    AT_DESTINATION,
    /** Ventana abierta sin llegada todavía. */
    ON_THE_WAY,
    /** Pasó el plazo de llegada sin llegar. */
    OVERDUE,
    /** Salió del destino durante la ventana. */
    AWAY,
    /** El dispositivo no responde durante una ventana (RF-041). */
    OFFLINE,
    /** Sin ventana abierta. */
    NO_WINDOW
  }

  /**
   * @param currentDestinationId destino de la sesión abierta
   * @param nextDestinationId y {@code nextWindowStartsAt}: la próxima ventana programada
   */
  public record ChildCard(
      ChildId childId,
      String displayName,
      ChildStatus status,
      @Nullable DestinationId currentDestinationId,
      @Nullable DestinationId nextDestinationId,
      @Nullable Instant nextWindowStartsAt,
      @Nullable DeviceStatus device) {}

  /**
   * Estado del dispositivo vinculado (RF-043): permisos, última conexión y batería.
   *
   * @param locationPermission always, while_in_use o denied
   * @param pairingStatus complete o incomplete
   */
  public record DeviceStatus(
      String locationPermission,
      boolean isPreciseLocation,
      boolean isBatteryOptimizationExempt,
      String pairingStatus,
      @Nullable Integer batteryLevel,
      @Nullable Instant lastSeenAt) {}
}
