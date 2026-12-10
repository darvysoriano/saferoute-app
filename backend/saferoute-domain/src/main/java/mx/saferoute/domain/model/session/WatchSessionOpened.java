package mx.saferoute.domain.model.session;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;

/** Se abrió la ventana de vigilancia; empieza el ciclo de verificación. */
public record WatchSessionOpened(
    WatchSessionId watchSessionId, ChildId childId, DestinationId destinationId, Instant occurredAt)
    implements DomainEvent {}
