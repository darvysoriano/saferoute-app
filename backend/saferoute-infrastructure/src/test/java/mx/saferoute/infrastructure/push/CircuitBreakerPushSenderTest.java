package mx.saferoute.infrastructure.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.application.port.PushSender;
import org.junit.jupiter.api.Test;

/** Circuit breaker hacia FCM: abre, rechaza sin llamar, prueba semiabierto y cierra. */
class CircuitBreakerPushSenderTest {

  private Instant now = Instant.parse("2026-11-23T12:00:00Z");
  private final Clock clock =
      new Clock() {
        @Override
        public ZoneOffset getZone() {
          return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
          return this;
        }

        @Override
        public Instant instant() {
          return now;
        }
      };
  private final Deque<Object> script = new ArrayDeque<>();
  private int calls;
  private final PushSender fcm =
      message -> {
        calls++;
        Object next = script.isEmpty() ? PushResult.sent("ok") : script.poll();
        if (next instanceof RuntimeException e) {
          throw e;
        }
        return (PushResult) next;
      };
  private final CircuitBreakerPushSender breaker =
      new CircuitBreakerPushSender(fcm, 3, Duration.ofSeconds(60), clock);
  private final PushMessage message = new PushMessage("t", Map.of(), true, "k");

  private static PushResult transientError() {
    return PushResult.failed(PushResult.Outcome.TRANSIENT, "UNAVAILABLE");
  }

  @Test
  void tresErroresSeguidos_abrenYLosEnviosNoLleganAFcm() {
    for (int i = 0; i < 3; i++) {
      script.add(transientError());
      breaker.send(message);
    }
    assertThat(breaker.state()).isEqualTo(CircuitBreakerPushSender.State.OPEN);

    PushResult rejected = breaker.send(message);

    assertThat(rejected.errorCode()).isEqualTo(CircuitBreakerPushSender.OPEN_CIRCUIT);
    assertThat(calls).isEqualTo(3);
  }

  @Test
  void trasElTiempoAbierto_pruebaSemiabiertaCierraOVuelveAAbrir() {
    for (int i = 0; i < 3; i++) {
      script.add(transientError());
      breaker.send(message);
    }
    now = now.plusSeconds(61);
    script.add(transientError());
    breaker.send(message);
    assertThat(breaker.state()).isEqualTo(CircuitBreakerPushSender.State.OPEN);

    now = now.plusSeconds(61);
    assertThat(breaker.send(message).outcome()).isEqualTo(PushResult.Outcome.SENT);
    assertThat(breaker.state()).isEqualTo(CircuitBreakerPushSender.State.CLOSED);
  }

  @Test
  void tokenRechazadoOExito_noCuentanComoFalla_yExcepcionSi() {
    script.add(transientError());
    script.add(transientError());
    script.add(PushResult.failed(PushResult.Outcome.UNREGISTERED, "UNREGISTERED"));
    breaker.send(message);
    breaker.send(message);
    breaker.send(message);
    assertThat(breaker.state()).isEqualTo(CircuitBreakerPushSender.State.CLOSED);

    script.add(transientError());
    script.add(transientError());
    script.add(new IllegalStateException("caída"));
    breaker.send(message);
    breaker.send(message);
    assertThatThrownBy(() -> breaker.send(message)).isInstanceOf(IllegalStateException.class);
    assertThat(breaker.state()).isEqualTo(CircuitBreakerPushSender.State.OPEN);
  }
}
