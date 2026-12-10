package mx.saferoute.domain.model.session;

import static org.assertj.core.api.Assertions.assertThat;

import mx.saferoute.domain.common.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WatchSessionStateMachineTest {

  @ParameterizedTest(name = "{0} → {1}: {2}")
  @CsvSource({
    "SCHEDULED, AWAITING, true",
    "SCHEDULED, PRESENT, false",
    "AWAITING, PRESENT, true",
    "AWAITING, OVERDUE, true",
    "OVERDUE, PRESENT, true",
    "PRESENT, AWAY, true",
    "AWAY, PRESENT, true",
    "PRESENT, OVERDUE, false",
    "PRESENT, CANCELLED, true",
    "AWAY, CLOSED, true",
    "CLOSED, PRESENT, false",
    "CANCELLED, AWAITING, false"
  })
  void isAllowed_parDeEstados_respetaElDiagramaDeLaSesion(
      WatchSessionStatus from, WatchSessionStatus to, boolean expected) {
    assertThat(WatchSessionStateMachine.isAllowed(from, to)).isEqualTo(expected);
  }

  @Test
  void transition_noPermitida_devuelveSes002() {
    Result<WatchSessionStatus> result =
        WatchSessionStateMachine.transition(WatchSessionStatus.CLOSED, WatchSessionStatus.PRESENT);

    assertThat(result.isFailure()).isTrue();
    assertThat(result.error().code()).isEqualTo("SES-002");
  }
}
