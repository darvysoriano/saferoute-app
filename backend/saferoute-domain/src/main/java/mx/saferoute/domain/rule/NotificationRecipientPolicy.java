package mx.saferoute.domain.rule;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationPreference;
import mx.saferoute.domain.model.notification.NotificationPriority;
import org.jspecify.annotations.Nullable;

/**
 * Decide qué tutores reciben un evento y con qué prioridad (RF-039, RF-053, RF-054). La preferencia
 * se resuelve en este orden: la del destino, la global del tutor y el valor por defecto del tipo.
 */
public final class NotificationRecipientPolicy {

  private NotificationRecipientPolicy() {}

  /**
   * Una notificación por tutor activo del grupo: pendiente si el aviso está activo, omitida si el
   * tutor lo desactivó (queda en la bandeja). El tutor que consultó la ubicación no recibe su
   * propia consulta.
   */
  public static List<Notification> plan(
      SafetyEvent event,
      Collection<GuardianId> activeGuardians,
      Collection<NotificationPreference> preferences) {
    return activeGuardians.stream()
        .filter(guardianId -> !event.actorGuardianId().map(guardianId::equals).orElse(false))
        .map(guardianId -> notificationFor(event, guardianId, preferences))
        .toList();
  }

  private static Notification notificationFor(
      SafetyEvent event, GuardianId guardianId, Collection<NotificationPreference> preferences) {
    Optional<NotificationPreference> preference =
        resolve(guardianId, event.type(), event.destinationId().orElse(null), preferences);
    boolean isEnabled = preference.map(NotificationPreference::isEnabled).orElse(true);
    boolean isPriority =
        preference
            .map(NotificationPreference::isPriority)
            .orElse(event.type().isPriorityByDefault());
    NotificationPriority priority =
        isPriority ? NotificationPriority.HIGH : NotificationPriority.NORMAL;
    return isEnabled && event.type().isPushed()
        ? Notification.pending(event.id(), guardianId, priority)
        : Notification.skipped(event.id(), guardianId, priority);
  }

  static Optional<NotificationPreference> resolve(
      GuardianId guardianId,
      SafetyEventType type,
      @Nullable DestinationId destinationId,
      Collection<NotificationPreference> preferences) {
    Optional<NotificationPreference> forDestination =
        destinationId == null
            ? Optional.empty()
            : preferences.stream()
                .filter(p -> p.guardianId().equals(guardianId) && p.eventType() == type)
                .filter(p -> destinationId.equals(p.destinationId()))
                .findFirst();
    if (forDestination.isPresent()) {
      return forDestination;
    }
    return preferences.stream()
        .filter(p -> p.guardianId().equals(guardianId) && p.eventType() == type)
        .filter(NotificationPreference::isGlobal)
        .findFirst();
  }
}
