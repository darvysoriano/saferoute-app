package mx.saferoute.domain.model.device;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.child.ChildId;

/** Se revocó o redujo el permiso de ubicación (RF-040). */
public record DeviceLocationPermissionRevoked(
    DeviceId deviceId, ChildId childId, LocationPermission locationPermission, Instant occurredAt)
    implements DomainEvent {}
