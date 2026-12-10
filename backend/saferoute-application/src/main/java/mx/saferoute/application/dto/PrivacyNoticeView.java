package mx.saferoute.application.dto;

import java.time.Instant;

/** Versión publicada del aviso de privacidad (RF-060, RF-061). */
public record PrivacyNoticeView(String version, Instant publishedAt, String url) {}
