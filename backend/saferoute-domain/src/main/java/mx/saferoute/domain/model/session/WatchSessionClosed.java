package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** La ventana terminó. */
public record WatchSessionClosed(
    WatchSessionId watchSessionId,
    ChildId childId,
    WatchSessionStatus finalStatus,
    Instant occurredAt)
    implements DomainEvent {}
