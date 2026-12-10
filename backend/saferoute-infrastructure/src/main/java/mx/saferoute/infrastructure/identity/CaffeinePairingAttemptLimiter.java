package mx.saferoute.infrastructure.identity;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.time.Instant;
import mx.saferoute.application.port.PairingAttemptLimiter;

/**
 * Límite de canjes fallidos en memoria, con una ventana fija que empieza en el primer fallo. Cada
 * instancia del API lleva su propia cuenta: con varias instancias el límite efectivo se multiplica
 * por su número, hasta llevarlo a PostgreSQL con Bucket4j.
 */
public final class CaffeinePairingAttemptLimiter implements PairingAttemptLimiter {

  private static final long MAX_TRACKED_CLIENTS = 100_000;

  private final int maxFailures;
  private final Duration window;
  private final Cache<String, Window> windows;

  public CaffeinePairingAttemptLimiter(int maxFailures, Duration window) {
    this.maxFailures = maxFailures;
    this.window = window;
    this.windows =
        Caffeine.newBuilder().maximumSize(MAX_TRACKED_CLIENTS).expireAfterWrite(window).build();
  }

  @Override
  public boolean isBlocked(String clientKey, Instant now) {
    Window current = windows.getIfPresent(clientKey);
    return current != null && current.isOpenAt(now, window) && current.failures() >= maxFailures;
  }

  @Override
  public void recordFailure(String clientKey, Instant now) {
    windows
        .asMap()
        .compute(
            clientKey,
            (key, current) ->
                current == null || !current.isOpenAt(now, window)
                    ? new Window(now, 1)
                    : new Window(current.startedAt(), current.failures() + 1));
  }

  @Override
  public void reset(String clientKey) {
    windows.invalidate(clientKey);
  }

  private record Window(Instant startedAt, int failures) {

    boolean isOpenAt(Instant now, Duration length) {
      return now.isBefore(startedAt.plus(length));
    }
  }
}
