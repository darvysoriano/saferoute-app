package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;
import org.jspecify.annotations.Nullable;

/** El dispositivo no responde desde hace más de 30 minutos durante la sesión (RF-041). */
public record DeviceOfflineDetected(
    WatchSessionId watchSessionId,
    ChildId childId,
    @Nullable Instant lastSeenAt,
    Instant occurredAt)
    implements DomainEvent {}
