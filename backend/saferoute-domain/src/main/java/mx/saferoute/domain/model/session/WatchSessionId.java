package mx.saferoute.domain.model.session;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador de la sesión de vigilancia. */
public record WatchSessionId(UUID value) {

  public WatchSessionId {
    Objects.requireNonNull(value, "value");
  }

  public static WatchSessionId newId() {
    return new WatchSessionId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
