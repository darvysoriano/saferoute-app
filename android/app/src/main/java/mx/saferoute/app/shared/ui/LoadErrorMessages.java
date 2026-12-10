package mx.saferoute.app.shared.ui;

import androidx.annotation.StringRes;
import mx.saferoute.app.R;
import mx.saferoute.app.core.data.LoadError;

/** Mensaje para el tutor de cada error de carga; nunca muestra el detalle técnico. */
public final class LoadErrorMessages {

  private LoadErrorMessages() {}

  @StringRes
  public static int of(LoadError error) {
    return switch (error) {
      case OFFLINE -> R.string.error_offline;
      case UNAUTHORIZED -> R.string.error_session;
      case FORBIDDEN, NOT_FOUND -> R.string.error_not_available;
      case INVALID_REQUEST -> R.string.error_invalid_request;
      case SERVER -> R.string.error_server;
    };
  }
}
