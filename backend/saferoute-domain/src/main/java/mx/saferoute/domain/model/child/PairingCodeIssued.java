package mx.saferoute.domain.model.child;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** Se generó un código de vinculación para el menor (RF-015). */
public record PairingCodeIssued(ChildId childId, Instant expiresAt, Instant occurredAt)
    implements DomainEvent {}
