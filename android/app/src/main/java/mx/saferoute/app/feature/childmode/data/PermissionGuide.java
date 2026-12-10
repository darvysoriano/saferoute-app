package mx.saferoute.app.feature.childmode.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Asistente de permisos del modo menor (RF-017, SDD §5.5): el orden importa porque Android exige
 * la ubicación en primer plano antes de pedir «Permitir siempre». El seguimiento es fiable solo con
 * los cuatro pasos completos.
 */
public final class PermissionGuide {

  /** Pasos del asistente, en el orden en que se piden. */
  public enum Step {
    PRECISE_LOCATION,
    BACKGROUND_LOCATION,
    NOTIFICATIONS,
    BATTERY_OPTIMIZATION
  }

  /** Un paso con su estado. */
  public record StepState(Step step, boolean isGranted) {}

  private PermissionGuide() {}

  public static List<StepState> steps(PermissionSnapshot snapshot) {
    return List.of(
        new StepState(Step.PRECISE_LOCATION, snapshot.hasPreciseLocation()),
        new StepState(Step.BACKGROUND_LOCATION, snapshot.hasBackgroundLocation()),
        new StepState(Step.NOTIFICATIONS, snapshot.hasNotifications()),
        new StepState(Step.BATTERY_OPTIMIZATION, snapshot.isBatteryOptimizationExempt()));
  }

  /** Siguiente paso por conceder, o nulo si ya están todos. */
  public static @Nullable Step next(PermissionSnapshot snapshot) {
    for (StepState state : steps(snapshot)) {
      if (!state.isGranted()) {
        return state.step();
      }
    }
    return null;
  }

  public static boolean isComplete(PermissionSnapshot snapshot) {
    return next(snapshot) == null;
  }

  /** Pasos concedidos de 4, para la barra de avance. */
  public static int grantedCount(PermissionSnapshot snapshot) {
    return (int) steps(snapshot).stream().filter(StepState::isGranted).count();
  }
}
