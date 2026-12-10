package mx.saferoute.app.testing;

import java.util.HashMap;
import java.util.Map;
import mx.saferoute.app.core.auth.KeyValueStore;

/** Almacén de sesión en memoria para las pruebas. */
public final class InMemoryKeyValueStore implements KeyValueStore {

  public final Map<String, String> values = new HashMap<>();

  @Override
  public String get(String key) {
    return values.get(key);
  }

  @Override
  public void put(String key, String value) {
    if (value == null) {
      values.remove(key);
    } else {
      values.put(key, value);
    }
  }

  @Override
  public void clear() {
    values.clear();
  }
}
