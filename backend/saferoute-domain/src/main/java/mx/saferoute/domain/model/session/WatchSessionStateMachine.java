package mx.saferoute.domain.model.session;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;

/**
 * Transiciones permitidas de la sesión de vigilancia (SDD §4.5). Función pura: no conoce el
 * agregado ni el reloj. Una transición no listada devuelve SES-002.
 */
public final class WatchSessionStateMachine {

  private static final Map<WatchSessionStatus, Set<WatchSessionStatus>> ALLOWED =
      new EnumMap<>(WatchSessionStatus.class);

  static {
    ALLOWED.put(
        WatchSessionStatus.SCHEDULED,
        EnumSet.of(WatchSessionStatus.AWAITING, WatchSessionStatus.CANCELLED));
    ALLOWED.put(
        WatchSessionStatus.AWAITING,
        EnumSet.of(
            WatchSessionStatus.PRESENT,
            WatchSessionStatus.OVERDUE,
            WatchSessionStatus.CLOSED,
            WatchSessionStatus.CANCELLED));
    ALLOWED.put(
        WatchSessionStatus.OVERDUE,
        EnumSet.of(
            WatchSessionStatus.PRESENT, WatchSessionStatus.CLOSED, WatchSessionStatus.CANCELLED));
    ALLOWED.put(
        WatchSessionStatus.PRESENT,
        EnumSet.of(
            WatchSessionStatus.AWAY, WatchSessionStatus.CLOSED, WatchSessionStatus.CANCELLED));
    ALLOWED.put(
        WatchSessionStatus.AWAY,
        EnumSet.of(
            WatchSessionStatus.PRESENT, WatchSessionStatus.CLOSED, WatchSessionStatus.CANCELLED));
    ALLOWED.put(WatchSessionStatus.CLOSED, EnumSet.noneOf(WatchSessionStatus.class));
    ALLOWED.put(WatchSessionStatus.CANCELLED, EnumSet.noneOf(WatchSessionStatus.class));
  }

  private WatchSessionStateMachine() {}

  public static boolean isAllowed(WatchSessionStatus from, WatchSessionStatus to) {
    return ALLOWED.get(from).contains(to);
  }

  public static Result<WatchSessionStatus> transition(
      WatchSessionStatus from, WatchSessionStatus to) {
    return isAllowed(from, to)
        ? Result.success(to)
        : Result.failure(
            Errors.Session.TRANSITION_NOT_ALLOWED.withDescription(
                "Transición no permitida: " + from + " → " + to));
  }
}
