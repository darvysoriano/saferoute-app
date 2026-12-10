package mx.saferoute.app.feature.events.data;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Evento del historial (RF-052); los nombres se resuelven con la caché al mostrarlo. */
public record HistoryEvent(
    String safetyEventId,
    EventType type,
    String childId,
    @Nullable String destinationId,
    Instant occurredAt,
    @Nullable String detectedBy,
    boolean isLocationUnverified,
    boolean hasLocation,
    @Nullable String actorGuardianId) {}
