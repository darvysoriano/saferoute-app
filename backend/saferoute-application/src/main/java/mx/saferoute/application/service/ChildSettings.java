package mx.saferoute.application.service;

import java.time.Duration;
import java.util.Objects;

/**
 * Parámetros de los menores y de la vinculación de su dispositivo.
 *
 * @param qrContentBase prefijo del enlace que codifica el QR; el código se agrega al final
 * @param maxPairingFailures canjes fallidos permitidos por cliente dentro de la ventana (DEV-003)
 * @param pairingFailureWindow ventana del límite de canjes fallidos
 */
public record ChildSettings(
    String qrContentBase, int maxPairingFailures, Duration pairingFailureWindow) {

  public ChildSettings {
    Objects.requireNonNull(qrContentBase, "qrContentBase");
    Objects.requireNonNull(pairingFailureWindow, "pairingFailureWindow");
    if (maxPairingFailures < 1) {
      throw new IllegalArgumentException("maxPairingFailures debe ser positivo");
    }
  }

  /** QA-FAM-08: el sexto canje erróneo en 15 minutos se rechaza. */
  public static ChildSettings defaults() {
    return new ChildSettings("saferoute://pair?code=", 5, Duration.ofMinutes(15));
  }
}
