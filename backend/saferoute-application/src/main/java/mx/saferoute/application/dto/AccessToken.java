package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.Objects;

/** Token de acceso firmado y su vencimiento. */
public record AccessToken(String value, Instant expiresAt) {

  public AccessToken {
    Objects.requireNonNull(value, "value");
    Objects.requireNonNull(expiresAt, "expiresAt");
  }
}
