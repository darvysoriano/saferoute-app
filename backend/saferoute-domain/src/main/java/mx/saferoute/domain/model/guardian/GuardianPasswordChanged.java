package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** La contraseña cambió: la aplicación revoca los tokens de refresco del tutor. */
public record GuardianPasswordChanged(GuardianId guardianId, Instant occurredAt)
    implements DomainEvent {}
