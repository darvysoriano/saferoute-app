package mx.saferoute.domain.model.guardian;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador del tutor. */
public record GuardianId(UUID value) {

  public GuardianId {
    Objects.requireNonNull(value, "value");
  }

  public static GuardianId newId() {
    return new GuardianId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
