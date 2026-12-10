package mx.saferoute.application.port;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Identidad extraída de un ID token de Google ya verificado. */
public record GoogleIdentity(
    String subject, String email, boolean isEmailVerified, @Nullable String name) {

  public GoogleIdentity {
    Objects.requireNonNull(subject, "subject");
    Objects.requireNonNull(email, "email");
  }
}
