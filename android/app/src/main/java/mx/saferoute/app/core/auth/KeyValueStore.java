package mx.saferoute.app.core.auth;

import org.jspecify.annotations.Nullable;

/** Almacén de cadenas de la sesión; en el teléfono va cifrado (EncryptedKeyValueStore). */
public interface KeyValueStore {

  @Nullable String get(String key);

  void put(String key, @Nullable String value);

  void clear();
}
