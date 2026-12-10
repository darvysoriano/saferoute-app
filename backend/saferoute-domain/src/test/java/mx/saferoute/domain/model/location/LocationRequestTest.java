package mx.saferoute.domain.model.location;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import mx.saferoute.domain.TestData;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.junit.jupiter.api.Test;

class LocationRequestTest {

  private final VigilanceSettings settings = VigilanceSettings.defaults();
  private final Instant now = Instant.parse("2026-11-09T14:00:00Z");

  @Test
  void onDemand_consultaDelTutor_venceALosTreintaSegundos() {
    LocationRequest request =
        LocationRequest.onDemand(ChildId.newId(), GuardianId.newId(), now, settings);

    assertThat(request.deadline()).isEqualTo(now.plusSeconds(30));
    assertThat(request.timeOut(now.plusSeconds(29))).isFalse();
    assertThat(request.timeOut(now.plusSeconds(30))).isTrue();
    assertThat(request.status()).isEqualTo(LocationRequestStatus.TIMED_OUT);
  }

  @Test
  void forSession_verificacion_venceALosCincoMinutos() {
    LocationRequest request =
        LocationRequest.forSession(
            ChildId.newId(),
            LocationRequestReason.VERIFICATION,
            WatchSessionId.newId(),
            now,
            settings);

    assertThat(request.deadline()).isEqualTo(now.plusSeconds(300));
  }

  @Test
  void fulfill_respuestaTardia_noCumpleLaSolicitud() {
    LocationRequest request =
        LocationRequest.onDemand(ChildId.newId(), GuardianId.newId(), now, settings);

    boolean isFulfilled =
        request.fulfill(TestData.fixAt(0, 10, now.plusSeconds(40)), now.plusSeconds(45));

    assertThat(isFulfilled).isFalse();
    assertThat(request.status()).isEqualTo(LocationRequestStatus.PENDING);
  }
}
