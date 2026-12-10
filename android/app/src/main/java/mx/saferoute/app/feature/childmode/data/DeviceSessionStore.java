package mx.saferoute.app.feature.childmode.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.time.Instant;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.auth.KeyValueStore;
import mx.saferoute.app.core.auth.TokenHolder;
import org.jspecify.annotations.Nullable;

/**
 * Credenciales del modo menor en el almacén cifrado, con claves propias para no mezclarse con la
 * sesión del tutor. {@link #paired()} avisa a la UI cuando se vincula o se desvincula.
 */
@Singleton
public class DeviceSessionStore implements TokenHolder {

  static final String DEVICE_ID = "device_id";
  static final String CHILD_ID = "device_child_id";
  static final String CHILD_NAME = "device_child_name";
  static final String ACCESS = "device_access_token";
  static final String REFRESH = "device_refresh_token";
  static final String CONFIG_VERSION = "device_config_version";
  static final String LAST_HEARTBEAT = "device_last_heartbeat";

  private final KeyValueStore store;
  private final MutableLiveData<Boolean> paired;

  @Inject
  public DeviceSessionStore(KeyValueStore store) {
    this.store = store;
    this.paired = new MutableLiveData<>(session() != null);
  }

  public LiveData<Boolean> paired() {
    return paired;
  }

  public synchronized @Nullable DeviceSession session() {
    String deviceId = store.get(DEVICE_ID);
    String childId = store.get(CHILD_ID);
    String access = store.get(ACCESS);
    String refresh = store.get(REFRESH);
    if (deviceId == null || childId == null || access == null || refresh == null) {
      return null;
    }
    String name = store.get(CHILD_NAME);
    return new DeviceSession(deviceId, childId, name == null ? "" : name, access, refresh, configVersion());
  }

  public synchronized void save(DeviceSession session) {
    store.put(DEVICE_ID, session.deviceId());
    store.put(CHILD_ID, session.childId());
    store.put(CHILD_NAME, session.childName());
    store.put(ACCESS, session.accessToken());
    store.put(REFRESH, session.refreshToken());
    store.put(CONFIG_VERSION, Integer.toString(session.configVersion()));
    paired.postValue(true);
  }

  public synchronized int configVersion() {
    String value = store.get(CONFIG_VERSION);
    try {
      return value == null ? 0 : Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  /** Versión de geocercas vigente que devolvió el último latido (RF-027). */
  public synchronized void updateConfigVersion(int version) {
    store.put(CONFIG_VERSION, Integer.toString(version));
  }

  public synchronized void markHeartbeat(Instant at) {
    store.put(LAST_HEARTBEAT, at.toString());
  }

  public synchronized @Nullable Instant lastHeartbeat() {
    String value = store.get(LAST_HEARTBEAT);
    try {
      return value == null ? null : Instant.parse(value);
    } catch (java.time.format.DateTimeParseException e) {
      return null;
    }
  }

  @Override
  public synchronized @Nullable String currentAccessToken() {
    return store.get(ACCESS);
  }

  @Override
  public synchronized @Nullable String refreshToken() {
    return store.get(REFRESH);
  }

  @Override
  public synchronized void updateTokens(String accessToken, Instant expiresAt, String refreshToken) {
    store.put(ACCESS, accessToken);
    store.put(REFRESH, refreshToken);
  }

  /** Desvinculado (el servidor rechazó el token): borra solo las claves del modo menor. */
  @Override
  public synchronized void clear() {
    boolean wasPaired = store.get(DEVICE_ID) != null;
    for (String key : new String[] {DEVICE_ID, CHILD_ID, CHILD_NAME, ACCESS, REFRESH, CONFIG_VERSION, LAST_HEARTBEAT}) {
      store.put(key, null);
    }
    if (wasPaired) {
      paired.postValue(false);
    }
  }
}
