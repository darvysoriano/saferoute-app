package mx.saferoute.infrastructure.scheduling;

import java.util.UUID;
import mx.saferoute.domain.model.session.WatchSessionId;

/**
 * Formato de los identificadores de instancia del ciclo de verificación, compartido con el Worker.
 */
public final class VerificationTaskIds {

  private VerificationTaskIds() {}

  public static String due(WatchSessionId watchSessionId, int cycle) {
    return watchSessionId.value() + ":" + cycle;
  }

  public static String timeout(WatchSessionId watchSessionId, int cycle, UUID locationRequestId) {
    return watchSessionId.value() + ":" + cycle + ":" + locationRequestId;
  }

  public static WatchSessionId session(String instanceId) {
    return new WatchSessionId(UUID.fromString(instanceId.split(":")[0]));
  }

  public static int cycle(String instanceId) {
    return Integer.parseInt(instanceId.split(":")[1]);
  }

  public static UUID locationRequest(String instanceId) {
    return UUID.fromString(instanceId.split(":")[2]);
  }
}
