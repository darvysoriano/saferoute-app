package mx.saferoute.app.shared.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import org.jspecify.annotations.Nullable;

/**
 * Destino inicial del grafo mientras MainViewModel decide la pantalla raíz; la actividad muestra
 * encima el indicador de carga o el error con reintento.
 */
public class StartupFragment extends Fragment {

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    return new FrameLayout(inflater.getContext());
  }
}
