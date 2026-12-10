package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Optional;
import mx.saferoute.application.dto.PrivacyNoticeView;

/** Detalle del aviso de privacidad vigente para mostrarlo en la app (GET /privacy/notice). */
public interface PrivacyNoticeCatalog {

  Optional<PrivacyNoticeView> findCurrent(Instant now);
}
