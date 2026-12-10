package mx.saferoute.app.core.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.jspecify.annotations.Nullable;

/**
 * Sesión del tutor: tokens, identidad y grupo familiar elegido (SDD §5.2). Es la fuente del token
 * para AuthInterceptor y del grupo para el panel y el historial. {@link #signedIn()} avisa a la UI
 * cuando la sesión empieza o termina (p. ej. si la renovación del token falla).
 */
@Singleton
public class SessionManager implements TokenHolder, CurrentFamilyGroup {

  static final String GUARDIAN_ID = "guardian_id";
  static final String DISPLAY_NAME = "display_name";
  static final String EMAIL = "email";
  static final String ACCESS_TOKEN = "access_token";
  static final String ACCESS_EXPIRES_AT = "access_expires_at";
  static final String REFRESH_TOKEN = "refresh_token";
  static final String FAMILY_GROUP_ID = "family_group_id";

  private final KeyValueStore store;
  private final MutableLiveData<Boolean> signedIn;

  @Inject
  public SessionManager(KeyValueStore store) {
    this.store = store;
    this.signedIn = new MutableLiveData<>(session() != null);
  }

  public LiveData<Boolean> signedIn() {
    return signedIn;
  }

  /** Sesión completa o nula si falta algún dato. */
  public synchronized @Nullable Session session() {
    String guardianId = store.get(GUARDIAN_ID);
    String access = store.get(ACCESS_TOKEN);
    String refresh = store.get(REFRESH_TOKEN);
    String expires = store.get(ACCESS_EXPIRES_AT);
    if (guardianId == null || access == null || refresh == null || expires == null) {
      return null;
    }
    Instant expiresAt;
    try {
      expiresAt = Instant.parse(expires);
    } catch (DateTimeParseException e) {
      return null;
    }
    return new Session(
        guardianId,
        valueOr(store.get(DISPLAY_NAME), ""),
        valueOr(store.get(EMAIL), ""),
        access,
        expiresAt,
        refresh,
        store.get(FAMILY_GROUP_ID));
  }

  public synchronized void start(Session session) {
    store.clear();
    store.put(GUARDIAN_ID, session.guardianId());
    store.put(DISPLAY_NAME, session.displayName());
    store.put(EMAIL, session.email());
    store.put(FAMILY_GROUP_ID, session.familyGroupId());
    putTokens(session.accessToken(), session.accessTokenExpiresAt(), session.refreshToken());
    publish(true);
  }

  @Override
  public synchronized void updateTokens(String accessToken, Instant expiresAt, String refreshToken) {
    putTokens(accessToken, expiresAt, refreshToken);
  }

  public synchronized void updateDisplayName(String displayName) {
    store.put(DISPLAY_NAME, displayName);
  }

  /** Grupo activo (RF-013); se recuerda en el teléfono. */
  public synchronized void selectGroup(@Nullable String familyGroupId) {
    store.put(FAMILY_GROUP_ID, familyGroupId);
  }

  @Override
  public synchronized void clear() {
    boolean wasSignedIn = store.get(ACCESS_TOKEN) != null;
    store.clear();
    if (wasSignedIn) {
      publish(false);
    }
  }

  @Override
  public synchronized @Nullable String currentAccessToken() {
    return store.get(ACCESS_TOKEN);
  }

  @Override
  public synchronized @Nullable String refreshToken() {
    return store.get(REFRESH_TOKEN);
  }

  @Override
  public synchronized @Nullable String familyGroupId() {
    return store.get(FAMILY_GROUP_ID);
  }

  private void putTokens(String accessToken, Instant expiresAt, String refreshToken) {
    store.put(ACCESS_TOKEN, accessToken);
    store.put(ACCESS_EXPIRES_AT, expiresAt.toString());
    store.put(REFRESH_TOKEN, refreshToken);
  }

  private void publish(boolean value) {
    signedIn.postValue(value);
  }

  private static String valueOr(@Nullable String value, String fallback) {
    return value == null ? fallback : value;
  }
}
