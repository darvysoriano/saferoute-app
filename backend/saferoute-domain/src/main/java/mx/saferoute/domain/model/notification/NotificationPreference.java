package mx.saferoute.domain.model.notification;

import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Preferencia de un tutor para un tipo de aviso, global (sin destino) o para un destino (RF-053).
 */
public record NotificationPreference(
    GuardianId guardianId,
    @Nullable DestinationId destinationId,
    SafetyEventType eventType,
    boolean isEnabled,
    boolean isPriority) {

  public NotificationPreference {
    Objects.requireNonNull(guardianId, "guardianId");
    Objects.requireNonNull(eventType, "eventType");
  }

  public Optional<DestinationId> destination() {
    return Optional.ofNullable(destinationId);
  }

  public boolean isGlobal() {
    return destinationId == null;
  }
}
