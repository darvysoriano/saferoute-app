package mx.saferoute.application.port;

import java.util.UUID;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.device.DeviceId;
import org.jspecify.annotations.Nullable;

/** Ubicaciones puntuales (tabla location_sample, retención 30 días; RF-044, RF-046). */
public interface LocationSampleStore {

  /**
   * @param source verification, on_demand o event
   */
  void save(
      DeviceId deviceId,
      ChildId childId,
      @Nullable UUID locationRequestId,
      String source,
      LocationFix fix);
}
