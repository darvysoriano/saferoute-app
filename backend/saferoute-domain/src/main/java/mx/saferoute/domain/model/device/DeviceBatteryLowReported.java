package mx.saferoute.domain.model.device;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** La batería bajó del umbral; la alerta se emite una vez por sesión activa (RF-042). */
public record DeviceBatteryLowReported(
    DeviceId deviceId, ChildId childId, BatteryLevel batteryLevel, Instant occurredAt)
    implements DomainEvent {}
