package mx.saferoute.domain.rule;

import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.model.device.Device;
import org.jspecify.annotations.Nullable;

/**
 * Resultado de una vinculación.
 *
 * @param pairedDevice dispositivo recién vinculado
 * @param replacedDevice dispositivo anterior, ya desvinculado, si existía
 */
public record PairingOutcome(Device pairedDevice, @Nullable Device replacedDevice) {

  public PairingOutcome {
    Objects.requireNonNull(pairedDevice, "pairedDevice");
  }

  public Optional<Device> replaced() {
    return Optional.ofNullable(replacedDevice);
  }
}
