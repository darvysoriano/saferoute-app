package mx.saferoute.application.port;

import java.util.Collection;
import java.util.List;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.NotificationPreference;

/** Preferencias de aviso de los tutores (tabla notification_preference, RF-053). */
public interface NotificationPreferenceRepository {

  /** Preferencias globales y por destino de esos tutores para ese tipo de evento. */
  List<NotificationPreference> findFor(Collection<GuardianId> guardianIds, SafetyEventType type);

  /** Todas las preferencias guardadas del tutor, globales y por destino. */
  List<NotificationPreference> findByGuardian(GuardianId guardianId);

  /** Crea o actualiza cada preferencia por (tutor, destino, tipo). */
  void saveAll(List<NotificationPreference> preferences);
}
