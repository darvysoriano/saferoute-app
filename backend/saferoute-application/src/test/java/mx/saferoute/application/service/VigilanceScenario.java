package mx.saferoute.application.service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceEventBatchResult;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.session.WatchSession;

/**
 * Escenario común de vigilancia. El reloj empieza el lunes 2026-11-09 a las 12:00 UTC (06:00 en
 * Ciudad de México). La escuela vigila de lunes a domingo de 07:00 a 14:00 locales (13:00 a 20:00
 * UTC) con hora esperada 07:30 y 15 minutos de tolerancia: el plazo de llegada vence a las 13:45
 * UTC.
 */
final class VigilanceScenario {

  static final double SCHOOL_LATITUDE = 19.371234;
  static final double SCHOOL_LONGITUDE = -99.178456;
  static final Instant WINDOW_OPENS = Instant.parse("2026-11-09T13:00:00Z");
  static final Instant ARRIVAL_DEADLINE = Instant.parse("2026-11-09T13:45:00Z");
  static final Instant WINDOW_CLOSES = Instant.parse("2026-11-09T20:00:00Z");

  final FamilyServiceFakes fakes = FamilyServiceFakes.create();
  final Guardian laura = fakes.guardian("Laura");
  final FamilyGroup group = fakes.groupOwnedBy(laura);
  final ChildView sofia = child("Sofía");
  final DeviceId device = pair(sofia);
  final DestinationView school = destination("Escuela");
  final SafetyEventService service = fakes.safetyEventService();

  ChildView child(String name) {
    return fakes
        .childService()
        .createChild(laura.id(), group.id(), new CreateChildCommand(name, 2016))
        .orElseThrow();
  }

  DeviceId pair(ChildView child) {
    ChildService children = fakes.childService();
    String code =
        children.issuePairingCode(laura.id(), child.childId()).orElseThrow().pairingCode();
    return children
        .pairDevice(
            new PairDeviceCommand(
                code, "motorola", "g54", "14", "1.0.0", null, true, UUID.randomUUID().toString()))
        .orElseThrow()
        .deviceId();
  }

  DestinationView destination(String name) {
    return fakes
        .destinationService()
        .createDestination(
            laura.id(),
            group.id(),
            new DestinationCommand(
                name,
                "school",
                null,
                SCHOOL_LATITUDE,
                SCHOOL_LONGITUDE,
                150,
                "America/Mexico_City",
                List.of(sofia.childId().value()),
                List.of(
                    new ScheduleCommand(
                        "weekly",
                        null,
                        EnumSet.allOf(DayOfWeek.class),
                        LocalTime.of(7, 0),
                        LocalTime.of(14, 0),
                        LocalTime.of(7, 30),
                        15))))
        .orElseThrow();
  }

  /** Sesión de hoy de la escuela. */
  WatchSession todaySession() {
    return session(school.destinationId(), LocalDate.of(2026, 11, 9));
  }

  WatchSession session(DestinationId destinationId, LocalDate date) {
    return fakes.watchSessions.byId.values().stream()
        .filter(session -> session.destinationId().equals(destinationId))
        .filter(session -> session.window().sessionDate().equals(date))
        .findFirst()
        .orElseThrow();
  }

  /** Avanza el reloj hasta {@code at}. */
  void at(Instant at) {
    fakes.account.clock.advance(Duration.between(fakes.account.clock.instant(), at));
  }

  /** Abre la ventana de hoy, como la tarea window-opened. */
  void openWindow() {
    at(WINDOW_OPENS.plusSeconds(60));
    fakes.watchSessionService().openSession(todaySession().id()).orElseThrow();
  }

  static DeviceEventCommand event(
      String type,
      DestinationId destinationId,
      Instant occurredAt,
      double latitude,
      double longitude,
      double accuracy,
      boolean isMock) {
    return new DeviceEventCommand(
        UUID.randomUUID(),
        type,
        destinationId.value(),
        occurredAt,
        latitude,
        longitude,
        accuracy,
        isMock);
  }

  /** Permanencia dentro del destino, en el centro. */
  DeviceEventCommand dwellInside() {
    return event(
        "GEOFENCE_DWELL",
        school.destinationId(),
        now(),
        SCHOOL_LATITUDE,
        SCHOOL_LONGITUDE,
        20,
        false);
  }

  /** Salida confirmada a unos 550 m del centro: fuera del radio más la histéresis. */
  DeviceEventCommand exitOutside() {
    return event(
        "GEOFENCE_EXIT",
        school.destinationId(),
        now(),
        SCHOOL_LATITUDE + 0.005,
        SCHOOL_LONGITUDE,
        20,
        false);
  }

  Instant now() {
    return fakes.account.clock.instant();
  }

  DeviceEventBatchResult send(DeviceEventCommand... events) {
    return service.registerDeviceEvents(device, List.of(events)).orElseThrow();
  }
}
