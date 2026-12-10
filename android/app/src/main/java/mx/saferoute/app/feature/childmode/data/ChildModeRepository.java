package mx.saferoute.app.feature.childmode.data;

import java.io.IOException;
import java.time.Clock;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.network.RemoteException;
import org.jspecify.annotations.Nullable;

/**
 * Operaciones del teléfono del menor: vinculación (RF-015), latido con permisos y batería (RF-017,
 * RF-040, RF-042), respuesta de ubicación a la verificación (RF-044) y token FCM. Métodos
 * bloqueantes: se llaman desde un hilo de fondo o un worker.
 */
@Singleton
public class ChildModeRepository {

  private final ChildModeRemote remote;
  private final DeviceSessionStore sessions;
  private final Clock clock;

  @Inject
  public ChildModeRepository(ChildModeRemote remote, DeviceSessionStore sessions, Clock clock) {
    this.remote = remote;
    this.sessions = sessions;
    this.clock = clock;
  }

  /** Canjea el código de 6 caracteres (texto o QR) y guarda las credenciales del dispositivo. */
  public Outcome<DeviceSession> pair(String code, ChildModeDtos.DeviceInfo device) {
    ChildModeDtos.PairRequest request = new ChildModeDtos.PairRequest();
    request.pairingCode = normalize(code);
    request.device = device;
    try {
      ChildModeDtos.PairResponse response = remote.pair(request);
      if (response.deviceId == null
          || response.child == null
          || response.child.childId == null
          || response.tokens == null
          || response.tokens.accessToken == null
          || response.tokens.refreshToken == null) {
        return Outcome.failure(LoadError.SERVER, null);
      }
      DeviceSession session =
          new DeviceSession(
              response.deviceId,
              response.child.childId,
              response.child.displayName == null ? "" : response.child.displayName,
              response.tokens.accessToken,
              response.tokens.refreshToken,
              // Ninguna geocerca aplicada todavía: GeofenceSyncWorker la registra y la reporta.
              0);
      sessions.save(session);
      return Outcome.success(session);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** El código del QR llega como enlace saferoute://pair?code=XXXXXX; el escrito, tal cual. */
  public static String normalize(String raw) {
    String value = raw.trim();
    int index = value.indexOf("code=");
    if (index >= 0) {
      value = value.substring(index + 5);
      int end = value.indexOf('&');
      value = end >= 0 ? value.substring(0, end) : value;
    }
    return value.replace(" ", "").toUpperCase(java.util.Locale.ROOT);
  }

  /**
   * Latido: devuelve la versión de geocercas vigente en el servidor; si es mayor que la aplicada,
   * HeartbeatWorker programa la sincronización. Un 401 ya cerró la sesión (desvinculado).
   */
  public Outcome<Integer> heartbeat(PermissionSnapshot permissions, @Nullable Integer batteryLevel) {
    ChildModeDtos.HeartbeatRequest request = new ChildModeDtos.HeartbeatRequest();
    request.locationPermission = permissions.locationPermission();
    request.isPreciseLocation = permissions.hasPreciseLocation();
    request.isBatteryOptimizationExempt = permissions.isBatteryOptimizationExempt();
    request.batteryLevel = batteryLevel;
    request.appliedConfigVersion = sessions.configVersion();
    try {
      int current = remote.heartbeat(request).configVersion;
      sessions.markHeartbeat(clock.instant());
      return Outcome.success(current);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** Respuesta a LOCATION_REQUEST (RF-044) o lectura espontánea si {@code requestId} es nulo. */
  public Outcome<Boolean> sendLocation(@Nullable String requestId, LocationReading reading) {
    ChildModeDtos.LocationRequest request = new ChildModeDtos.LocationRequest();
    request.locationRequestId = requestId;
    request.latitude = reading.latitude();
    request.longitude = reading.longitude();
    request.accuracyMeters = reading.accuracyMeters();
    request.capturedAt = reading.capturedAt().toString();
    request.isMock = reading.isMock();
    try {
      remote.location(request);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-027: geocercas vigentes de los destinos asignados al menor. */
  public Outcome<GeofenceConfig> geofences() {
    try {
      return Outcome.success(ChildModeMapper.geofences(remote.geofences()));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-036: envía un lote de la cola y devuelve los identificadores que ya puede borrar. */
  public Outcome<java.util.List<String>> sendEvents(java.util.List<mx.saferoute.app.core.data.DeviceEventEntity> batch) {
    try {
      return Outcome.success(ChildModeMapper.processed(remote.events(ChildModeMapper.events(batch))));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<Boolean> updatePushToken(String token) {
    try {
      remote.pushToken(token);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }
}
