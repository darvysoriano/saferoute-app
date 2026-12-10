package mx.saferoute.app.core.notifications;

/**
 * Qué hacer tras un intento de registrar o retirar el token en el backend. WorkManager reintenta
 * con espera exponencial (30 s, 60 s, 120 s…) los errores de red y los transitorios.
 */
public final class PushRetryPolicy {

  /** Tras este número de intentos se deja de reintentar; el próximo arranque lo vuelve a enviar. */
  public static final int MAX_ATTEMPTS = 8;

  public enum Decision {
    SUCCESS,
    RETRY,
    FAILURE
  }

  private PushRetryPolicy() {}

  /**
   * @param httpStatus código HTTP de la respuesta, o 0 si no hubo respuesta (sin red)
   * @param attempt intento en curso, desde 0
   */
  public static Decision decide(int httpStatus, int attempt) {
    if (httpStatus >= 200 && httpStatus < 300) {
      return Decision.SUCCESS;
    }
    boolean isTransient = httpStatus == 0 || httpStatus == 408 || httpStatus == 429 || httpStatus >= 500;
    if (isTransient && attempt + 1 < MAX_ATTEMPTS) {
      return Decision.RETRY;
    }
    // 401 (sin sesión) y 422 (token rechazado, NTF-001) no se corrigen reintentando.
    return Decision.FAILURE;
  }
}
