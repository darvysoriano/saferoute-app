package mx.saferoute.domain.rule;

import java.time.Instant;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSession;

/**
 * Decide qué significa una lectura para una sesión: llegada, salida, regreso o nada (SDD §8.2,
 * §9.3). Combina la geometría ({@link GeofenceEvaluator}) con el estado del agregado; no modifica
 * nada: la capa de aplicación aplica la decisión al agregado.
 */
public final class SessionPositionEvaluator {

  private SessionPositionEvaluator() {}

  public static PositionDecision evaluate(
      WatchSession session,
      Destination destination,
      LocationFix fix,
      Instant now,
      VigilanceSettings settings) {
    GeofencePosition position =
        GeofenceEvaluator.classify(destination.center(), destination.radius().meters(), fix);
    if (position == GeofencePosition.INSUFFICIENT_ACCURACY) {
      return session.status().isOpen()
          ? PositionDecision.REQUEST_FRESH_LOCATION
          : PositionDecision.NO_CHANGE;
    }
    return switch (session.status()) {
      case AWAITING, OVERDUE ->
          position == GeofencePosition.INSIDE
              ? PositionDecision.REGISTER_ARRIVAL
              : PositionDecision.NO_CHANGE;
      case PRESENT -> decideWhilePresent(session, position, now, settings);
      case AWAY ->
          position == GeofencePosition.INSIDE
              ? PositionDecision.REGISTER_RETURN
              : PositionDecision.NO_CHANGE;
      case SCHEDULED, CLOSED, CANCELLED -> PositionDecision.NO_CHANGE;
    };
  }

  /**
   * Una lectura reciente y precisa se reutiliza en el ciclo de verificación sin despertar al
   * dispositivo (SDD §9.3).
   */
  public static boolean isReusable(LocationFix fix, Instant now, VigilanceSettings settings) {
    return fix.accuracyMeters() <= GeofenceEvaluator.MAX_ACCEPTED_ACCURACY_METERS
        && !fix.capturedAt().isAfter(now)
        && fix.ageAt(now).compareTo(settings.readingReuseWindow()) <= 0;
  }

  private static PositionDecision decideWhilePresent(
      WatchSession session, GeofencePosition position, Instant now, VigilanceSettings settings) {
    return switch (position) {
      case INSIDE -> PositionDecision.CONFIRMED_INSIDE;
      case OUTSIDE -> {
        if (session.pendingDepartureSince().isEmpty()) {
          yield PositionDecision.SUSPECT_DEPARTURE;
        }
        yield session.isDepartureConfirmable(now, settings)
            ? PositionDecision.CONFIRM_DEPARTURE
            : PositionDecision.NO_CHANGE;
      }
      case AMBIGUOUS, INSUFFICIENT_ACCURACY -> PositionDecision.NO_CHANGE;
    };
  }
}
