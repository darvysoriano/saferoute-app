package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import mx.saferoute.application.dto.DashboardView;
import org.jspecify.annotations.Nullable;

/**
 * Panel del grupo (pantalla Inicio): eventos de hoy en la zona del tutor y una tarjeta por menor
 * con su estado y el de su dispositivo (RF-043, RF-055).
 */
public record DashboardResponse(
    LocalDate date, String timeZone, EventCounts today, List<Child> children) {

  /**
   * @param status at_destination, on_the_way, overdue, away, offline o no_window
   */
  @Schema(name = "DashboardChild")
  public record Child(
      UUID childId,
      String displayName,
      String status,
      @Nullable UUID currentDestinationId,
      @Nullable UUID nextDestinationId,
      @Nullable Instant nextWindowStartsAt,
      @Nullable Device device) {}

  /** Estado del dispositivo vinculado (RF-043). */
  @Schema(name = "DashboardDevice")
  public record Device(
      String locationPermission,
      boolean isPreciseLocation,
      boolean isBatteryOptimizationExempt,
      String pairingStatus,
      @Nullable Integer batteryLevel,
      @Nullable Instant lastSeenAt) {}

  public static DashboardResponse from(DashboardView view) {
    return new DashboardResponse(
        view.date(),
        view.timeZone().getId(),
        EventCounts.from(view.today()),
        view.children().stream().map(DashboardResponse::child).toList());
  }

  private static Child child(DashboardView.ChildCard card) {
    DashboardView.DeviceStatus device = card.device();
    return new Child(
        card.childId().value(),
        card.displayName(),
        card.status().name().toLowerCase(Locale.ROOT),
        card.currentDestinationId() == null ? null : card.currentDestinationId().value(),
        card.nextDestinationId() == null ? null : card.nextDestinationId().value(),
        card.nextWindowStartsAt(),
        device == null
            ? null
            : new Device(
                device.locationPermission(),
                device.isPreciseLocation(),
                device.isBatteryOptimizationExempt(),
                device.pairingStatus(),
                device.batteryLevel(),
                device.lastSeenAt()));
  }
}
