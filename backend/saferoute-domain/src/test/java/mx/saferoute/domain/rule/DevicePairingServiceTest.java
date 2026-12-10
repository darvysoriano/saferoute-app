package mx.saferoute.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.device.DeviceInfo;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DevicePairingServiceTest {

  private final Instant now = Instant.parse("2026-11-09T12:00:00Z");
  private final DeviceInfo info = new DeviceInfo("motorola", "moto g54", "14", "1.0.0");
  private Child child;

  @BeforeEach
  void setUp() {
    child = Child.register(FamilyGroupId.newId(), new DisplayName("Sofía"), null, now);
    child.issuePairingCode("code-hash", now);
  }

  @Test
  void pair_codigoVigenteConDispositivoPrevio_desvinculaElAnterior() {
    child.issuePairingCode("first", now);
    PairingOutcome first =
        DevicePairingService.pair(child, null, "first", info, null, true, now).orElseThrow();
    child.issuePairingCode("second", now);

    PairingOutcome second =
        DevicePairingService.pair(child, first.pairedDevice(), "second", info, null, true, now)
            .orElseThrow();

    assertThat(second.replaced()).contains(first.pairedDevice());
    assertThat(first.pairedDevice().isActive()).isFalse();
    assertThat(second.pairedDevice().isActive()).isTrue();
  }

  @Test
  void pair_sinGooglePlayServices_devuelveDev004YNoConsumeElCodigo() {
    Result<PairingOutcome> rejected =
        DevicePairingService.pair(child, null, "code-hash", info, null, false, now);
    Result<PairingOutcome> retried =
        DevicePairingService.pair(child, null, "code-hash", info, null, true, now);

    assertThat(rejected.error().code()).isEqualTo("DEV-004");
    assertThat(retried.isSuccess()).isTrue();
  }

  @Test
  void pair_codigoVencido_devuelveDev001() {
    Result<PairingOutcome> result =
        DevicePairingService.pair(
            child, null, "code-hash", info, null, true, now.plus(Duration.ofMinutes(15)));

    assertThat(result.error().code()).isEqualTo("DEV-001");
  }

  @Test
  void pair_codigoYaUsado_devuelveDev001() {
    DevicePairingService.pair(child, null, "code-hash", info, null, true, now);

    assertThat(
            DevicePairingService.pair(child, null, "code-hash", info, null, true, now)
                .error()
                .code())
        .isEqualTo("DEV-001");
  }
}
