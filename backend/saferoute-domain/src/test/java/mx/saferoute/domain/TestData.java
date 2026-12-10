package mx.saferoute.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationIcon;
import mx.saferoute.domain.model.destination.DestinationSchedule;
import mx.saferoute.domain.model.destination.Radius;
import mx.saferoute.domain.model.destination.Recurrence;
import mx.saferoute.domain.model.destination.ToleranceMinutes;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.session.SessionWindow;
import mx.saferoute.domain.model.session.WatchSession;

/** Datos de prueba compartidos. Horas fijas: ninguna prueba consulta el reloj del sistema. */
public final class TestData {

  public static final ZoneId MEXICO_CITY = ZoneId.of("America/Mexico_City");
  public static final GeoPoint SCHOOL = new GeoPoint(19.371234, -99.178456);

  /** Lunes 9 de noviembre de 2026. */
  public static final LocalDate MONDAY = LocalDate.of(2026, 11, 9);

  /** 07:00 en Ciudad de México (UTC−6). */
  public static final Instant WINDOW_START = Instant.parse("2026-11-09T13:00:00Z");

  /** 14:00 en Ciudad de México. */
  public static final Instant WINDOW_END = Instant.parse("2026-11-09T20:00:00Z");

  /** 07:30 + 15 min de tolerancia. */
  public static final Instant ARRIVAL_DEADLINE = Instant.parse("2026-11-09T13:45:00Z");

  private TestData() {}

  public static DestinationSchedule weekdaySchedule() {
    return DestinationSchedule.define(
            new Recurrence.Weekly(
                EnumSet.of(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY)),
            LocalTime.of(7, 0),
            LocalTime.of(14, 0),
            LocalTime.of(7, 30),
            ToleranceMinutes.DEFAULT)
        .orElseThrow();
  }

  public static Destination school(ChildId childId) {
    return Destination.create(
            FamilyGroupId.newId(),
            new DisplayName("Escuela"),
            DestinationIcon.SCHOOL,
            null,
            SCHOOL,
            Radius.DEFAULT,
            MEXICO_CITY,
            Set.of(childId),
            List.of(weekdaySchedule()),
            WINDOW_START.minusSeconds(86_400))
        .orElseThrow();
  }

  public static SessionWindow mondayWindow() {
    return new SessionWindow(MONDAY, WINDOW_START, WINDOW_END, ARRIVAL_DEADLINE);
  }

  /** Sesión ya abierta (awaiting) de la escuela, sin eventos pendientes. */
  public static WatchSession openSession(Destination destination, ChildId childId) {
    WatchSession session =
        WatchSession.schedule(
            destination.activeSchedules().getFirst().id(),
            destination.id(),
            childId,
            mondayWindow());
    session.open(WINDOW_START);
    session.pullDomainEvents();
    return session;
  }

  /** Lectura desplazada hacia el norte de la escuela. 0.001° de latitud ≈ 111 m. */
  public static LocationFix fixAt(
      double latitudeOffset, double accuracyMeters, Instant capturedAt) {
    return new LocationFix(
        new GeoPoint(SCHOOL.latitude() + latitudeOffset, SCHOOL.longitude()),
        accuracyMeters,
        capturedAt,
        false);
  }
}
