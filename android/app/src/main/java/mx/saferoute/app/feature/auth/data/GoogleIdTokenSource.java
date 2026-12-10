package mx.saferoute.app.feature.auth.data;

import android.app.Activity;

/**
 * Obtiene el ID token de Google del usuario (RF-002). Aísla Credential Manager para probar la
 * pantalla sin Google Play Services.
 */
public interface GoogleIdTokenSource {

  /** Falso si la variante no tiene configurado el client ID de servidor de Google. */
  boolean isAvailable();

  void request(Activity activity, Callback callback);

  /** Se invoca en el hilo principal. */
  interface Callback {

    void onToken(String idToken);

    /** {@code isCancelled}: el usuario cerró el selector de cuentas; no se muestra error. */
    void onError(boolean isCancelled);
  }
}
