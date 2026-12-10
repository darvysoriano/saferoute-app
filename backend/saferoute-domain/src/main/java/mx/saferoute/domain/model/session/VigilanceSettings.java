package mx.saferoute.domain.model.session;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Parámetros temporales de la vigilancia (SDD §8, §9). Los valores por defecto son los del PRD; el
 * perfil dev puede reducirlos para pruebas locales (SDD §15.4).
 *
 * @param verificationInterval intervalo entre ciclos de verificación (20 min, RF-044)
 * @param verificationResponseTimeout espera de la ubicación en un ciclo (5 min)
 * @param arrivalConfirmationTimeout espera de una ubicación para confirmar llegada o plazo (2 min)
 * @param onDemandTimeout espera de una consulta del tutor (30 s, RF-050)
 * @param departureConfirmationDelay permanencia fuera para confirmar una salida (3 min, RF-032)
 * @param failedCheckRetryDelay reintento tras un ciclo sin respuesta (10 min)
 * @param offlineThreshold tiempo sin contacto para alertar sin conexión (30 min, RF-041)
 * @param readingReuseWindow antigüedad máxima de una lectura reutilizable (5 min)
 * @param clockSkewTolerance desfase tolerado entre el reloj del dispositivo y el servidor (2 min)
 */
public record VigilanceSettings(
    Duration verificationInterval,
    Duration verificationResponseTimeout,
    Duration arrivalConfirmationTimeout,
    Duration onDemandTimeout,
    Duration departureConfirmationDelay,
    Duration failedCheckRetryDelay,
    Duration offlineThreshold,
    Duration readingReuseWindow,
    Duration clockSkewTolerance) {

  public VigilanceSettings {
    requirePositive(verificationInterval, "verificationInterval");
    requirePositive(verificationResponseTimeout, "verificationResponseTimeout");
    requirePositive(arrivalConfirmationTimeout, "arrivalConfirmationTimeout");
    requirePositive(onDemandTimeout, "onDemandTimeout");
    requirePositive(departureConfirmationDelay, "departureConfirmationDelay");
    requirePositive(failedCheckRetryDelay, "failedCheckRetryDelay");
    requirePositive(offlineThreshold, "offlineThreshold");
    requirePositive(readingReuseWindow, "readingReuseWindow");
    requirePositive(clockSkewTolerance, "clockSkewTolerance");
  }

  /** Valores del PRD y el SDD. */
  public static VigilanceSettings defaults() {
    return new VigilanceSettings(
        Duration.ofMinutes(20),
        Duration.ofMinutes(5),
        Duration.ofMinutes(2),
        Duration.ofSeconds(30),
        Duration.ofMinutes(3),
        Duration.ofMinutes(10),
        Duration.ofMinutes(30),
        Duration.ofMinutes(5),
        Duration.ofMinutes(2));
  }

  /**
   * Hora efectiva de un evento del dispositivo: si su reloj adelanta más de lo tolerado, se usa la
   * hora de recepción (SDD §8.2). La hora reportada se conserva aparte para deduplicar.
   */
  public Instant effectiveOccurredAt(Instant reportedAt, Instant receivedAt) {
    return reportedAt.isAfter(receivedAt.plus(clockSkewTolerance)) ? receivedAt : reportedAt;
  }

  private static void requirePositive(Duration value, String name) {
    Objects.requireNonNull(value, name);
    if (value.isNegative() || value.isZero()) {
      throw new IllegalArgumentException(name + " debe ser positivo");
    }
  }
}
