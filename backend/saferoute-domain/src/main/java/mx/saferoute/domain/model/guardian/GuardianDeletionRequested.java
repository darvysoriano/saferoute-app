package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** El tutor pidió eliminar su cuenta: se programa el borrado de sus datos (RF-063). */
public record GuardianDeletionRequested(GuardianId guardianId, Instant occurredAt)
    implements DomainEvent {}
