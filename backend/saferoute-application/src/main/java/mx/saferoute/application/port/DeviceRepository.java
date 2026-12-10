package mx.saferoute.application.port;

import java.util.Optional;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;

/** Persistencia del agregado Device. */
public interface DeviceRepository {

  Optional<Device> findById(DeviceId deviceId);

  /** Dispositivo vinculado y activo del menor; hay como máximo uno (RF-016). */
  Optional<Device> findActiveByChild(ChildId childId);

  /**
   * Guarda y aplica el cambio de inmediato: al reemplazar un dispositivo, la desvinculación del
   * anterior debe llegar a la base antes del alta del nuevo (uq_device_child_id_active).
   */
  void save(Device device);
}
