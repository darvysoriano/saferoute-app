package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** El tutor verificó su correo (RF-003). */
public record GuardianEmailVerified(GuardianId guardianId, Instant occurredAt)
    implements DomainEvent {}
