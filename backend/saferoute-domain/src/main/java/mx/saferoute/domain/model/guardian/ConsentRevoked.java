package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** El tutor revocó un consentimiento. */
public record ConsentRevoked(GuardianId guardianId, ConsentScope scope, Instant occurredAt)
    implements DomainEvent {}
