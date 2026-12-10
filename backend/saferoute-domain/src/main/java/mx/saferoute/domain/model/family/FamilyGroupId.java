package mx.saferoute.domain.model.family;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador del grupo familiar. */
public record FamilyGroupId(UUID value) {

  public FamilyGroupId {
    Objects.requireNonNull(value, "value");
  }

  public static FamilyGroupId newId() {
    return new FamilyGroupId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
