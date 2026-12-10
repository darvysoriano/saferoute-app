package mx.saferoute.domain.model.location;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador de la solicitud de ubicación. */
public record LocationRequestId(UUID value) {

  public LocationRequestId {
    Objects.requireNonNull(value, "value");
  }

  public static LocationRequestId newId() {
    return new LocationRequestId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
