package mx.saferoute.application.dto;

import java.time.Instant;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Evento del historial (RF-052). {@code actorGuardianId} identifica al tutor que consultó la
 * ubicación (RF-051). Las coordenadas no se incluyen: {@code hasLocation} indica si la vista de
 * ubicaciones (RF-046) tiene un punto para este evento.
 *
 * @param detectedBy en minúsculas, como en la base: geofence_dwell, verification…
 */
public record HistoryItem(
    SafetyEventId safetyEventId,
    SafetyEventType type,
    ChildId childId,
    @Nullable DestinationId destinationId,
    Instant occurredAt,
    @Nullable String detectedBy,
    boolean isLocationUnverified,
    boolean hasLocation,
    @Nullable GuardianId actorGuardianId) {}
