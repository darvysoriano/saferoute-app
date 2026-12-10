package mx.saferoute.domain.model.event;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador del evento de seguridad. */
public record SafetyEventId(UUID value) {

  public SafetyEventId {
    Objects.requireNonNull(value, "value");
  }

  public static SafetyEventId newId() {
    return new SafetyEventId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
