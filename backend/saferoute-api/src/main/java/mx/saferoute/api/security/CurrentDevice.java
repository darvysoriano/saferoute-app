package mx.saferoute.api.security;

import java.util.UUID;
import mx.saferoute.domain.model.device.DeviceId;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Dispositivo autenticado de la petición: el claim sub del token de alcance device. Que siga
 * vinculado lo comprueba el servicio (política ChildDevice, DEV-002).
 */
public final class CurrentDevice {

  private CurrentDevice() {}

  public static DeviceId of(Jwt jwt) {
    return new DeviceId(UUID.fromString(jwt.getSubject()));
  }
}
