package mx.saferoute.app.testing;

import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;

/** Vacía la cola del hilo principal de Robolectric (LiveData.postValue, transacciones). */
public final class MainLooper {

  private MainLooper() {}

  public static void idle() {
    shadowOf(Looper.getMainLooper()).idle();
  }
}
