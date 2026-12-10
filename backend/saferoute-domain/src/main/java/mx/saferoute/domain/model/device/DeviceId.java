package mx.saferoute.domain.model.device;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador del dispositivo vinculado. */
public record DeviceId(UUID value) {

  public DeviceId {
    Objects.requireNonNull(value, "value");
  }

  public static DeviceId newId() {
    return new DeviceId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
