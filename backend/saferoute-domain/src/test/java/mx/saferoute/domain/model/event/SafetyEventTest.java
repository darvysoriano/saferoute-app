package mx.saferoute.domain.model.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.junit.jupiter.api.Test;

class SafetyEventTest {

  private final Instant now = Instant.parse("2026-11-09T14:00:00Z");

  @Test
  void oncePerSession_llegadaYLlegadaTardia_compartenClave() {
    WatchSessionId sessionId = WatchSessionId.newId();

    assertThat(DedupKey.oncePerSession(SafetyEventType.LATE_ARRIVAL, sessionId))
        .isEqualTo(DedupKey.oncePerSession(SafetyEventType.ARRIVAL, sessionId));
  }

  @Test
  void record_ubicacionSimulada_quedaComoNoVerificadaYEmiteEvento() {
    LocationFix mocked = new LocationFix(new GeoPoint(19.37, -99.17), 10, now, true);

    SafetyEvent event =
        SafetyEvent.record(
            SafetyEventType.ARRIVAL,
            ChildId.newId(),
            null,
            null,
            now,
            mocked,
            DetectedBy.GEOFENCE_DWELL,
            DedupKey.perSource(SafetyEventType.ARRIVAL, UUID.randomUUID()));

    assertThat(event.isLocationUnverified()).isTrue();
    assertThat(event.pullDomainEvents()).singleElement().isInstanceOf(SafetyEventRecorded.class);
  }
}
