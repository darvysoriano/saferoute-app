package mx.saferoute.application.port;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Resultado de un envío a FCM (SDD §10.3).
 *
 * @param messageId identificador de FCM cuando se aceptó
 * @param errorCode código del proveedor cuando falló
 */
public record PushResult(Outcome outcome, @Nullable String messageId, @Nullable String errorCode) {

  public PushResult {
    Objects.requireNonNull(outcome, "outcome");
  }

  public enum Outcome {
    /** Aceptado por FCM. */
    SENT,
    /** El token ya no existe: se invalida y no se reintenta. */
    UNREGISTERED,
    /** Error permanente del mensaje o del token: no se reintenta. */
    REJECTED,
    /** Error transitorio (cuota, servicio no disponible): se reintenta con espera exponencial. */
    TRANSIENT
  }

  public static PushResult sent(String messageId) {
    return new PushResult(Outcome.SENT, messageId, null);
  }

  public static PushResult failed(Outcome outcome, String errorCode) {
    return new PushResult(outcome, null, errorCode);
  }
}
