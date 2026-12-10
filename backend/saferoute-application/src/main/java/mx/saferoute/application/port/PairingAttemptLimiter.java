package mx.saferoute.application.port;

import java.time.Instant;

/**
 * Límite de canjes fallidos de códigos de vinculación por cliente (DEV-003, QA-FAM-08): el código
 * tiene solo 6 dígitos y el límite frena la búsqueda por fuerza bruta.
 */
public interface PairingAttemptLimiter {

  boolean isBlocked(String clientKey, Instant now);

  void recordFailure(String clientKey, Instant now);

  void reset(String clientKey);
}
