package mx.saferoute.domain.model.device;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** Un dispositivo quedó vinculado al menor (RF-015). */
public record DevicePaired(DeviceId deviceId, ChildId childId, Instant occurredAt)
    implements DomainEvent {}
