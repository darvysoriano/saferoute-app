package mx.saferoute.api.controller.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mx.saferoute.application.dto.DashboardView;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.HistoryPage;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Mapeo de las vistas de aplicación a las respuestas del API (RF-043, RF-052, RF-055). */
class ResponseMappersTest {

  private static final Instant AT = Instant.parse("2026-11-09T13:40:00Z");

  @Test
  @Tag("RF-043")
  void dashboard_conDispositivoYSinDestinos_mapeaTodosLosCampos() {
    ChildId childId = new ChildId(UUID.randomUUID());
    DestinationId school = new DestinationId(UUID.randomUUID());
    DashboardView view =
        new DashboardView(
            LocalDate.of(2026, 11, 9),
            ZoneId.of("America/Mexico_City"),
            List.of(
                new DashboardView.ChildCard(
                    childId,
                    "Sofía",
                    DashboardView.ChildStatus.ON_THE_WAY,
                    school,
                    school,
                    AT,
                    new DashboardView.DeviceStatus("always", true, false, "complete", 42, AT)),
                new DashboardView.ChildCard(
                    new ChildId(UUID.randomUUID()),
                    "Mateo",
                    DashboardView.ChildStatus.NO_WINDOW,
                    null,
                    null,
                    null,
                    null)),
            Map.of(SafetyEventType.LATE_ARRIVAL, 1L, SafetyEventType.ARRIVAL, 2L));

    DashboardResponse response = DashboardResponse.from(view);

    DashboardResponse.Child sofia = response.children().get(0);
    assertEquals("on_the_way", sofia.status());
    assertEquals(school.value(), sofia.currentDestinationId());
    assertEquals(
        new DashboardResponse.Device("always", true, false, "complete", 42, AT), sofia.device());
    DashboardResponse.Child mateo = response.children().get(1);
    assertNull(mateo.currentDestinationId());
    assertNull(mateo.nextDestinationId());
    assertNull(mateo.device());
    assertEquals(3, response.today().arrivals());
    assertEquals(1, response.today().lateArrivals());
    assertEquals("America/Mexico_City", response.timeZone());
  }

  @Test
  @Tag("RF-052")
  void historial_camposOpcionales_seMapeanONulos() {
    GuardianId actor = new GuardianId(UUID.randomUUID());
    HistoryItem query =
        new HistoryItem(
            new SafetyEventId(UUID.randomUUID()),
            SafetyEventType.LOCATION_QUERY,
            new ChildId(UUID.randomUUID()),
            null,
            AT,
            null,
            false,
            true,
            actor);
    HistoryItem arrival =
        new HistoryItem(
            new SafetyEventId(UUID.randomUUID()),
            SafetyEventType.ARRIVAL,
            new ChildId(UUID.randomUUID()),
            new DestinationId(UUID.randomUUID()),
            AT,
            "geofence",
            true,
            false,
            null);

    HistoryResponse response =
        HistoryResponse.from(new HistoryPage(List.of(query, arrival), "cursor", AT, true));

    assertEquals(actor.value(), response.items().get(0).actorGuardianId());
    assertNull(response.items().get(0).destinationId());
    assertNull(response.items().get(1).actorGuardianId());
    assertEquals("geofence", response.items().get(1).detectedBy());
    assertEquals("cursor", response.nextCursor());
  }

  @Test
  @Tag("RF-055")
  void conteos_alertasDelDispositivo_sumanSusTipos() {
    EventCounts counts =
        EventCounts.from(
            Map.of(
                SafetyEventType.PERMISSION_REVOKED, 1L,
                SafetyEventType.DEVICE_OFFLINE, 2L,
                SafetyEventType.BATTERY_LOW, 3L,
                SafetyEventType.DEVICE_RECONNECTED, 4L,
                SafetyEventType.RETURN, 5L));
    assertEquals(6, counts.deviceAlerts());
    assertEquals(5, counts.reEntries());
    assertEquals(15, counts.total());
  }
}
