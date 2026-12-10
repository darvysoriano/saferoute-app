package mx.saferoute.domain.model.device;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import mx.saferoute.domain.model.child.ChildId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeviceTest {

  private final Instant now = Instant.parse("2026-11-09T12:00:00Z");
  private Device device;

  @BeforeEach
  void setUp() {
    device =
        Device.pair(
                ChildId.newId(), new DeviceInfo("google", "pixel", "16", "1.0.0"), null, true, now)
            .orElseThrow();
    device.applyStatus(report(LocationPermission.ALWAYS, 80, now));
    device.pullDomainEvents();
  }

  private DeviceStatusReport report(LocationPermission permission, int battery, Instant at) {
    return new DeviceStatusReport(permission, true, true, new BatteryLevel(battery), 1, at);
  }

  @Test
  void applyStatus_permisoReducido_emitePermisoRevocado() {
    device.applyStatus(report(LocationPermission.WHILE_IN_USE, 80, now.plusSeconds(60)));

    assertThat(device.pairingStatus()).isEqualTo(PairingStatus.INCOMPLETE);
    assertThat(device.pullDomainEvents())
        .singleElement()
        .isInstanceOf(DeviceLocationPermissionRevoked.class);
  }

  @Test
  void applyStatus_bateriaBajaRepetida_emiteUnSoloAviso() {
    device.applyStatus(report(LocationPermission.ALWAYS, 14, now.plusSeconds(60)));
    device.applyStatus(report(LocationPermission.ALWAYS, 10, now.plusSeconds(120)));

    assertThat(device.pullDomainEvents())
        .singleElement()
        .isInstanceOf(DeviceBatteryLowReported.class);
  }

  @Test
  void applyStatus_dispositivoDesvinculado_devuelveDev002() {
    device.unpair(now);

    assertThat(device.applyStatus(report(LocationPermission.ALWAYS, 80, now)).error().code())
        .isEqualTo("DEV-002");
  }

  @Test
  void isSilentAt_sinContactoMasDelUmbral_esSilencioso() {
    assertThat(device.isSilentAt(now.plus(Duration.ofMinutes(30)), Duration.ofMinutes(30)))
        .isFalse();
    assertThat(device.isSilentAt(now.plus(Duration.ofMinutes(31)), Duration.ofMinutes(30)))
        .isTrue();
  }
}
