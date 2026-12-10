package mx.saferoute.domain.model.destination;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador de un horario de destino. */
public record DestinationScheduleId(UUID value) {

  public DestinationScheduleId {
    Objects.requireNonNull(value, "value");
  }

  public static DestinationScheduleId newId() {
    return new DestinationScheduleId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
