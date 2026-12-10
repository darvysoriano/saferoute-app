package mx.saferoute.domain.model.notification;

import java.util.Objects;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;

/** Identificador de la notificación. */
public record NotificationId(UUID value) {

  public NotificationId {
    Objects.requireNonNull(value, "value");
  }

  public static NotificationId newId() {
    return new NotificationId(UuidV7.next());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
