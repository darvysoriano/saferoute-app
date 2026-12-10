package mx.saferoute.domain.rule;

import java.time.Instant;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceInfo;
import org.jspecify.annotations.Nullable;

/**
 * Vinculación del dispositivo del menor (RF-015, RF-016). Coordina dos agregados: canjea el código
 * del menor y crea el dispositivo, desvinculando el anterior para que haya uno solo activo.
 */
public final class DevicePairingService {

  private DevicePairingService() {}

  /**
   * Comprueba primero la compatibilidad del dispositivo, para no consumir el código si no se puede
   * vincular (DEV-004). Un código inválido o vencido devuelve DEV-001.
   */
  public static Result<PairingOutcome> pair(
      Child child,
      @Nullable Device currentDevice,
      String pairingCodeHash,
      DeviceInfo deviceInfo,
      @Nullable String pushToken,
      boolean hasGooglePlayServices,
      Instant now) {
    Result<Device> newDevice =
        Device.pair(child.id(), deviceInfo, pushToken, hasGooglePlayServices, now);
    if (newDevice.isFailure()) {
      return Result.failure(newDevice.error());
    }
    Result<Void> redemption = child.redeemPairingCode(pairingCodeHash, now);
    if (redemption.isFailure()) {
      return Result.failure(redemption.error());
    }
    Device replaced = null;
    if (currentDevice != null && currentDevice.isActive()) {
      currentDevice.unpair(now);
      replaced = currentDevice;
    }
    return Result.success(new PairingOutcome(newDevice.orElseThrow(), replaced));
  }
}
