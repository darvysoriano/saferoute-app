package mx.saferoute.app.core.data;

/** Causa por la que no se obtuvo la versión del servidor; la UI elige el mensaje. */
public enum LoadError {
  OFFLINE,
  UNAUTHORIZED,
  FORBIDDEN,
  NOT_FOUND,
  INVALID_REQUEST,
  SERVER;

  /** Estado HTTP 0 = sin respuesta (sin red o tiempo agotado). */
  public static LoadError fromHttpStatus(int status) {
    return switch (status) {
      case 0 -> OFFLINE;
      case 401 -> UNAUTHORIZED;
      case 403 -> FORBIDDEN;
      case 404 -> NOT_FOUND;
      case 400, 422 -> INVALID_REQUEST;
      default -> status >= 500 || status == 429 ? SERVER : INVALID_REQUEST;
    };
  }
}
