package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import mx.saferoute.domain.common.DomainEvent;

/** El tutor otorgó un consentimiento (RF-060). */
public record ConsentGranted(
    GuardianId guardianId, ConsentScope scope, String privacyNoticeVersion, Instant occurredAt)
    implements DomainEvent {}
