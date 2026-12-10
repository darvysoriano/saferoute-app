package mx.saferoute.domain.common;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Lectura de ubicación reportada por el dispositivo del menor (ETS §1.4.4). */
public record LocationFix(
    GeoPoint point, double accuracyMeters, Instant capturedAt, boolean isMock) {

  public LocationFix {
    Objects.requireNonNull(point, "point");
    Objects.requireNonNull(capturedAt, "capturedAt");
    if (Double.isNaN(accuracyMeters) || accuracyMeters < 0.0) {
      throw new IllegalArgumentException("Precisión inválida: " + accuracyMeters);
    }
  }

  /** Antigüedad de la lectura respecto de {@code now}. */
  public Duration ageAt(Instant now) {
    return Duration.between(capturedAt, now);
  }
}
