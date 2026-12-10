package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.Objects;

/** Par de tokens entregado al cliente: acceso (15 min) y refresco rotativo (30 días). */
public record TokenPair(
    AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt) {

  public TokenPair {
    Objects.requireNonNull(accessToken, "accessToken");
    Objects.requireNonNull(refreshToken, "refreshToken");
    Objects.requireNonNull(refreshTokenExpiresAt, "refreshTokenExpiresAt");
  }
}
