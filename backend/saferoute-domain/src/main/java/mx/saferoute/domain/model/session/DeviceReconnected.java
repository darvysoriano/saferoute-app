package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** El dispositivo volvió a responder tras una alerta de sin conexión. */
public record DeviceReconnected(WatchSessionId watchSessionId, ChildId childId, Instant occurredAt)
    implements DomainEvent {}
