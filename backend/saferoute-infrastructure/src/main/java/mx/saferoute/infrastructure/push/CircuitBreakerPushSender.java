package mx.saferoute.infrastructure.push;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.application.port.PushSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Corta el circuito hacia FCM tras {@code failureThreshold} errores transitorios seguidos: durante
 * {@code openDuration} responde TRANSIENT sin llamar al proveedor, y dispatch-notification
 * reprograma con espera exponencial (SDD §10.3). Pasado ese tiempo deja pasar un envío de prueba
 * (semiabierto): si sale bien, cierra; si falla, vuelve a abrir. Un token rechazado no cuenta como
 * falla del proveedor.
 */
public final class CircuitBreakerPushSender implements PushSender {

  static final String OPEN_CIRCUIT = "CIRCUIT_OPEN";

  private static final Logger LOG = LoggerFactory.getLogger(CircuitBreakerPushSender.class);

  /** Estado del circuito. */
  public enum State {
    CLOSED,
    OPEN,
    HALF_OPEN
  }

  private final PushSender delegate;
  private final int failureThreshold;
  private final Duration openDuration;
  private final Clock clock;
  private int consecutiveFailures;
  private Instant openedAt = Instant.EPOCH;
  private State state = State.CLOSED;

  public CircuitBreakerPushSender(
      PushSender delegate, int failureThreshold, Duration openDuration, Clock clock) {
    this.delegate = delegate;
    this.failureThreshold = failureThreshold;
    this.openDuration = openDuration;
    this.clock = clock;
  }

  @Override
  public PushResult send(PushMessage message) {
    if (!allowRequest()) {
      return PushResult.failed(PushResult.Outcome.TRANSIENT, OPEN_CIRCUIT);
    }
    PushResult result;
    try {
      result = delegate.send(message);
    } catch (RuntimeException e) {
      onFailure();
      throw e;
    }
    if (result.outcome() == PushResult.Outcome.TRANSIENT) {
      onFailure();
    } else {
      onSuccess();
    }
    return result;
  }

  public synchronized State state() {
    return state;
  }

  private synchronized boolean allowRequest() {
    if (state == State.OPEN && !clock.instant().isBefore(openedAt.plus(openDuration))) {
      state = State.HALF_OPEN;
      return true;
    }
    return state != State.OPEN;
  }

  private synchronized void onSuccess() {
    consecutiveFailures = 0;
    state = State.CLOSED;
  }

  private synchronized void onFailure() {
    consecutiveFailures++;
    if (state == State.HALF_OPEN || consecutiveFailures >= failureThreshold) {
      if (state != State.OPEN) {
        LOG.warn(
            "Circuito de avisos push abierto tras {} errores transitorios", consecutiveFailures);
      }
      state = State.OPEN;
      openedAt = clock.instant();
    }
  }
}
