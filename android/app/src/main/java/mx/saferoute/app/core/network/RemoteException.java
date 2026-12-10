package mx.saferoute.app.core.network;

import java.io.IOException;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import org.jspecify.annotations.Nullable;

/** Respuesta no exitosa del API, o sin respuesta (estado 0), con su código problem+json. */
public final class RemoteException extends IOException {

  private static final long serialVersionUID = 1L;

  private final int httpStatus;
  private final @Nullable String problemCode;

  public RemoteException(int httpStatus, String message) {
    this(httpStatus, message, null);
  }

  public RemoteException(int httpStatus, String message, @Nullable String problemCode) {
    super(message);
    this.httpStatus = httpStatus;
    this.problemCode = problemCode;
  }

  public int httpStatus() {
    return httpStatus;
  }

  public @Nullable String problemCode() {
    return problemCode;
  }

  public LoadError error() {
    return LoadError.fromHttpStatus(httpStatus);
  }

  /** Convierte cualquier fallo de E/S en el error de carga correspondiente. */
  public static LoadError errorOf(IOException e) {
    return e instanceof RemoteException remote ? remote.error() : LoadError.OFFLINE;
  }

  /** Fallo de E/S como {@link Outcome} con el código del catálogo, si lo hay. */
  public static <T> Outcome<T> outcomeOf(IOException e) {
    return Outcome.failure(
        errorOf(e), e instanceof RemoteException remote ? remote.problemCode() : null);
  }
}
