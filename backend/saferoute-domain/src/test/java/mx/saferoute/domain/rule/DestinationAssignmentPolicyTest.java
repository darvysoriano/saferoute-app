package mx.saferoute.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import mx.saferoute.domain.model.child.ChildId;
import org.junit.jupiter.api.Test;

class DestinationAssignmentPolicyTest {

  private final ChildId childId = ChildId.newId();

  @Test
  void checkCapacity_menorConDiezDestinos_devuelveDst002() {
    assertThat(
            DestinationAssignmentPolicy.checkCapacity(Set.of(childId), Map.of(childId, 10L))
                .error()
                .code())
        .isEqualTo("DST-002");
  }

  @Test
  void checkCapacity_menorConNueveDestinos_permiteElDecimo() {
    assertThat(
            DestinationAssignmentPolicy.checkCapacity(Set.of(childId), Map.of(childId, 9L))
                .isSuccess())
        .isTrue();
  }
}
