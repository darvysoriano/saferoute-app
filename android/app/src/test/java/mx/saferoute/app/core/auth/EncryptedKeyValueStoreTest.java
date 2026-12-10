package mx.saferoute.app.core.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.core.app.ApplicationProvider;
import com.google.crypto.tink.Aead;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Cifrado de la sesión con dato asociado por clave (RNF-SEG-04). */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class EncryptedKeyValueStoreTest {

  /** AEAD de prueba: invierte los bytes y antepone el dato asociado; falla si no coincide. */
  private static final Aead FAKE_AEAD =
      new Aead() {
        @Override
        public byte[] encrypt(byte[] plaintext, byte[] associatedData) {
          byte[] reversed = reverse(plaintext);
          byte[] out = Arrays.copyOf(associatedData, associatedData.length + 1 + reversed.length);
          out[associatedData.length] = ':';
          System.arraycopy(reversed, 0, out, associatedData.length + 1, reversed.length);
          return out;
        }

        @Override
        public byte[] decrypt(byte[] ciphertext, byte[] associatedData) throws GeneralSecurityException {
          if (ciphertext.length <= associatedData.length
              || !Arrays.equals(Arrays.copyOf(ciphertext, associatedData.length), associatedData)) {
            throw new GeneralSecurityException("dato asociado distinto");
          }
          return reverse(Arrays.copyOfRange(ciphertext, associatedData.length + 1, ciphertext.length));
        }
      };

  private static byte[] reverse(byte[] value) {
    byte[] out = new byte[value.length];
    for (int i = 0; i < value.length; i++) {
      out[i] = value[value.length - 1 - i];
    }
    return out;
  }

  private final SharedPreferences preferences =
      ApplicationProvider.getApplicationContext().getSharedPreferences("test", Context.MODE_PRIVATE);

  @Test
  public void putYGet_cifranConLaClaveComoDatoAsociado() {
    EncryptedKeyValueStore store = new EncryptedKeyValueStore(preferences, FAKE_AEAD);
    store.put("token", "secreto");

    assertEquals("secreto", store.get("token"));
    assertNotEquals("secreto", preferences.getString("token", null));
    preferences.edit().putString("otra", preferences.getString("token", null)).commit();
    assertNull(store.get("otra"));
    preferences.edit().putString("rota", "%%%").commit();
    assertNull(store.get("rota"));
    assertNull(store.get("nada"));

    store.put("token", null);
    assertNull(store.get("token"));
    store.put("a", "1");
    store.clear();
    assertNull(store.get("a"));
  }

  @Test
  public void put_cifradoFallido_lanzaIllegalState() {
    Aead broken =
        new Aead() {
          @Override
          public byte[] encrypt(byte[] plaintext, byte[] associatedData) throws GeneralSecurityException {
            throw new GeneralSecurityException("sin clave");
          }

          @Override
          public byte[] decrypt(byte[] ciphertext, byte[] associatedData) {
            return "x".getBytes(StandardCharsets.UTF_8);
          }
        };
    EncryptedKeyValueStore store = new EncryptedKeyValueStore(preferences, broken);
    assertThrows(IllegalStateException.class, () -> store.put("token", "v"));
  }
}
