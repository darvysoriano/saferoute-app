package mx.saferoute.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import mx.saferoute.application.dto.PrivacyNoticeView;
import mx.saferoute.infrastructure.persistence.repository.CachedPrivacyNotices;
import org.junit.jupiter.api.Test;

/** Caché del aviso de privacidad vigente. */
class CachedPrivacyNoticesTest {

  @Test
  void consultasRepetidas_vanUnaVezALaBaseHastaInvalidar() {
    AtomicInteger queries = new AtomicInteger();
    PrivacyNoticeView notice = new PrivacyNoticeView("2026-10", Instant.EPOCH, "https://x");
    CachedPrivacyNotices cache =
        new CachedPrivacyNotices(
            now -> {
              queries.incrementAndGet();
              return Optional.of(notice);
            },
            Duration.ofMinutes(5),
            Clock.systemUTC());

    assertThat(cache.findCurrentVersion(Instant.now())).contains("2026-10");
    assertThat(cache.findCurrent(Instant.now())).contains(notice);
    assertThat(queries).hasValue(1);

    cache.invalidate();
    cache.findCurrent(Instant.now());
    assertThat(queries).hasValue(2);
  }
}
