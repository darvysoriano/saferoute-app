package mx.saferoute.application.port;

import java.util.List;
import java.util.Optional;
import mx.saferoute.application.dto.InboxItem;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationId;
import org.jspecify.annotations.Nullable;

/**
 * Persistencia del agregado Notification y lectura de la bandeja del tutor (tabla notification).
 */
public interface NotificationRepository {

  /**
   * Inserta la notificación si no existe otra del mismo evento para el mismo tutor
   * (uq_notification_safety_event_id_guardian_id). Devuelve si la insertó.
   */
  boolean insertIfAbsent(Notification notification);

  Optional<Notification> findById(NotificationId notificationId);

  void save(Notification notification);

  /**
   * Bandeja del tutor, de la más reciente a la más antigua (SDD §10.4: fuente de verdad).
   *
   * @param before cursor: notificación a partir de la cual seguir; nulo para la primera página
   */
  List<InboxItem> findInbox(GuardianId guardianId, @Nullable NotificationId before, int limit);
}
