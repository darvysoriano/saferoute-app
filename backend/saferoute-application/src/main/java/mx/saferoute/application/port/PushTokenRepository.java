package mx.saferoute.application.port;

import java.time.Instant;
import java.util.List;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Tokens FCM de las apps del tutor (tabla guardian_push_token, SDD §10.5). */
public interface PushTokenRepository {

  /**
   * Registra o renueva el token. Un token ya registrado por otro tutor pasa al nuevo: es el mismo
   * teléfono con otra sesión. Un token invalidado vuelve a quedar activo.
   */
  void register(GuardianId guardianId, String token, Instant now);

  /** Lo elimina al cerrar sesión; solo si pertenece a ese tutor. */
  void unregister(GuardianId guardianId, String token);

  /** Tokens vigentes del tutor: puede tener la app en varios teléfonos. */
  List<String> findActive(GuardianId guardianId);

  /** FCM respondió UNREGISTERED: el token ya no sirve (SDD §10.4). */
  void invalidate(String token, Instant now);
}
