package mx.saferoute.domain.model.device;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** Un dispositivo quedó desvinculado: se revocan sus tokens (RF-016, RF-019). */
public record DeviceUnpaired(DeviceId deviceId, ChildId childId, Instant occurredAt)
    implements DomainEvent {}
