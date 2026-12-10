package mx.saferoute.api.controller.dto;

import java.time.Instant;
import mx.saferoute.application.dto.PrivacyNoticeView;

/** Aviso de privacidad vigente (GET /privacy/notice; RF-060, RF-061). */
public record PrivacyNoticeResponse(String version, Instant publishedAt, String url) {

  public static PrivacyNoticeResponse from(PrivacyNoticeView view) {
    return new PrivacyNoticeResponse(view.version(), view.publishedAt(), view.url());
  }
}
