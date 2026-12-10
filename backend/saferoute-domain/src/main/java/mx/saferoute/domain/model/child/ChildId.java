package mx.saferoute.domain.model.child;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador del menor. */
public record ChildId(UUID value) {

  public ChildId {
    Objects.requireNonNull(value, "value");
  }

  public static ChildId newId() {
    return new ChildId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
