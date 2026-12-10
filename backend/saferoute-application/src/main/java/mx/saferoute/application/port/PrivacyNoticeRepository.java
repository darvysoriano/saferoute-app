package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Optional;

/** Versiones publicadas del aviso de privacidad (RF-060, RF-061). */
public interface PrivacyNoticeRepository {

  /** Versión vigente en {@code now}: la publicada más reciente. */
  Optional<String> findCurrentVersion(Instant now);
}
