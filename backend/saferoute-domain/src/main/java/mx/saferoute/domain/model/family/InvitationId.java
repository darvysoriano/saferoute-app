package mx.saferoute.domain.model.family;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador de una invitación. */
public record InvitationId(UUID value) {

  public InvitationId {
    Objects.requireNonNull(value, "value");
  }

  public static InvitationId newId() {
    return new InvitationId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
