package mx.saferoute.infrastructure.push;

import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import java.time.Duration;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.application.port.PushSender;
import org.jspecify.annotations.Nullable;

/**
 * Envío por FCM HTTP v1 con Firebase Admin SDK (SDD §10.3). Solo mensajes de datos: el texto lo
 * construye la app (RNF-PRI-07). Los errores se clasifican para que el servicio invalide el token,
 * descarte el mensaje o reintente con espera exponencial.
 */
public final class FcmPushSender implements PushSender {

  /** Un aviso de más de una hora ya no sirve como alerta; queda en la bandeja. */
  static final Duration TIME_TO_LIVE = Duration.ofHours(1);

  /** Envío de un mensaje; separado para probar la clasificación sin red. */
  @FunctionalInterface
  public interface Client {
    String send(Message message) throws FirebaseMessagingException;
  }

  private final Client client;

  public FcmPushSender(Client client) {
    this.client = client;
  }

  public static FcmPushSender using(FirebaseMessaging messaging) {
    return new FcmPushSender(messaging::send);
  }

  @Override
  public PushResult send(PushMessage message) {
    try {
      return PushResult.sent(client.send(toFcm(message)));
    } catch (FirebaseMessagingException e) {
      MessagingErrorCode code = e.getMessagingErrorCode();
      return PushResult.failed(outcome(code), code == null ? "UNKNOWN" : code.name());
    }
  }

  static Message toFcm(PushMessage message) {
    return Message.builder()
        .setToken(message.token())
        .putAllData(message.data())
        .setAndroidConfig(
            AndroidConfig.builder()
                .setPriority(
                    message.isHighPriority()
                        ? AndroidConfig.Priority.HIGH
                        : AndroidConfig.Priority.NORMAL)
                .setTtl(TIME_TO_LIVE.toMillis())
                .setCollapseKey(message.collapseKey())
                .build())
        .build();
  }

  /**
   * UNREGISTERED: el token dejó de existir. INVALID_ARGUMENT, SENDER_ID_MISMATCH y
   * THIRD_PARTY_AUTH_ERROR: el mensaje o la configuración no se corrigen reintentando. El resto
   * (cuota, servicio no disponible, error interno o desconocido) es transitorio.
   */
  static PushResult.Outcome outcome(@Nullable MessagingErrorCode code) {
    if (code == null) {
      return PushResult.Outcome.TRANSIENT;
    }
    return switch (code) {
      case UNREGISTERED -> PushResult.Outcome.UNREGISTERED;
      case INVALID_ARGUMENT, SENDER_ID_MISMATCH, THIRD_PARTY_AUTH_ERROR ->
          PushResult.Outcome.REJECTED;
      case QUOTA_EXCEEDED, UNAVAILABLE, INTERNAL -> PushResult.Outcome.TRANSIENT;
    };
  }
}
