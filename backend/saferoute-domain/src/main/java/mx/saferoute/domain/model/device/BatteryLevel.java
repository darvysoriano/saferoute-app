package mx.saferoute.domain.model.device;

/** Nivel de batería en porcentaje. */
public record BatteryLevel(int percent) {

  /** Umbral de alerta de batería baja (RF-042). */
  public static final int LOW_THRESHOLD = 15;

  public BatteryLevel {
    if (percent < 0 || percent > 100) {
      throw new IllegalArgumentException("Nivel de batería fuera de rango: " + percent);
    }
  }

  public boolean isLow() {
    return percent < LOW_THRESHOLD;
  }
}
