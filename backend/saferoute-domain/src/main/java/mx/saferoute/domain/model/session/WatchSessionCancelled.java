package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** La sesión se canceló por un cambio del destino. */
public record WatchSessionCancelled(
    WatchSessionId watchSessionId, ChildId childId, Instant occurredAt) implements DomainEvent {}
