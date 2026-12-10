package mx.saferoute.infrastructure.persistence.repository;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import mx.saferoute.application.dto.PrivacyNoticeView;
import mx.saferoute.application.port.PrivacyNoticeCatalog;
import mx.saferoute.application.port.PrivacyNoticeRepository;

/**
 * Caché del aviso de privacidad vigente: se consulta en cada registro, inicio de sesión con Google,
 * consentimiento y perfil, y cambia pocas veces al año. Una versión nueva se ve a lo sumo {@code
 * ttl} después de publicarse.
 */
public final class CachedPrivacyNotices implements PrivacyNoticeRepository, PrivacyNoticeCatalog {

  private static final String KEY = "current";

  private final LoadingCache<String, Optional<PrivacyNoticeView>> cache;

  public CachedPrivacyNotices(PrivacyNoticeCatalog delegate, Duration ttl, Clock clock) {
    this.cache =
        Caffeine.newBuilder()
            .expireAfterWrite(ttl)
            .maximumSize(1)
            .build(key -> delegate.findCurrent(clock.instant()));
  }

  @Override
  public Optional<PrivacyNoticeView> findCurrent(Instant now) {
    return cache.get(KEY);
  }

  @Override
  public Optional<String> findCurrentVersion(Instant now) {
    return findCurrent(now).map(PrivacyNoticeView::version);
  }

  public void invalidate() {
    cache.invalidateAll();
  }
}
