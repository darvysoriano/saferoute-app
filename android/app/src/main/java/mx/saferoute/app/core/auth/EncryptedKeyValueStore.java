package mx.saferoute.app.core.auth;

import android.content.SharedPreferences;
import android.util.Base64;
import com.google.crypto.tink.Aead;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import org.jspecify.annotations.Nullable;

/**
 * Cifra cada valor con AES-256-GCM de Tink y una clave del Android Keystore (SecureTokenStore, SDD
 * §5.2; RNF-SEG-04). La clave se usa como dato asociado: un valor copiado a otra clave no descifra.
 * Un valor que no descifra (p. ej. tras restaurar el teléfono) se trata como ausente.
 */
public final class EncryptedKeyValueStore implements KeyValueStore {

  private final SharedPreferences preferences;
  private final Aead aead;

  public EncryptedKeyValueStore(SharedPreferences preferences, Aead aead) {
    this.preferences = preferences;
    this.aead = aead;
  }

  @Override
  public @Nullable String get(String key) {
    String stored = preferences.getString(key, null);
    if (stored == null) {
      return null;
    }
    try {
      byte[] plain = aead.decrypt(Base64.decode(stored, Base64.NO_WRAP), associated(key));
      return new String(plain, StandardCharsets.UTF_8);
    } catch (GeneralSecurityException | IllegalArgumentException e) {
      return null;
    }
  }

  @Override
  public void put(String key, @Nullable String value) {
    if (value == null) {
      preferences.edit().remove(key).apply();
      return;
    }
    try {
      byte[] cipher = aead.encrypt(value.getBytes(StandardCharsets.UTF_8), associated(key));
      preferences.edit().putString(key, Base64.encodeToString(cipher, Base64.NO_WRAP)).apply();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("No se pudo cifrar la sesión", e);
    }
  }

  @Override
  public void clear() {
    preferences.edit().clear().apply();
  }

  private static byte[] associated(String key) {
    return key.getBytes(StandardCharsets.UTF_8);
  }
}
