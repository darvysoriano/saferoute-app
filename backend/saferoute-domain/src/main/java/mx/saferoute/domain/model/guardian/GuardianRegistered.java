package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** Un tutor creó su cuenta. */
public record GuardianRegistered(
    GuardianId guardianId, Email email, boolean isEmailVerified, Instant occurredAt)
    implements DomainEvent {}
