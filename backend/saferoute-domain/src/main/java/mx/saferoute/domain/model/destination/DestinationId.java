package mx.saferoute.domain.model.destination;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador del destino. */
public record DestinationId(UUID value) {

  public DestinationId {
    Objects.requireNonNull(value, "value");
  }

  public static DestinationId newId() {
    return new DestinationId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
