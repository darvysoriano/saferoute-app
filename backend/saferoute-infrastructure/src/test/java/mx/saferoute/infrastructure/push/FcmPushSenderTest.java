package mx.saferoute.infrastructure.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Clasificación de las respuestas de FCM (SDD §10.3, §10.4), sin red. */
@Tag("RF-039")
class FcmPushSenderTest {

  private static final PushMessage MESSAGE =
      new PushMessage(
          "token-1", Map.of("kind", "SAFETY_EVENT", "type", "ARRIVAL"), true, "child:ARRIVAL");

  @Test
  void send_aceptado_devuelveElIdentificadorDeFcm() {
    List<Message> sent = new ArrayList<>();
    FcmPushSender sender =
        new FcmPushSender(message -> {
          sent.add(message);
          return "projects/saferoute/messages/123";
        });

    PushResult result = sender.send(MESSAGE);

    assertThat(result.outcome()).isEqualTo(PushResult.Outcome.SENT);
    assertThat(result.messageId()).isEqualTo("projects/saferoute/messages/123");
    assertThat(sent).hasSize(1);
  }

  @ParameterizedTest
  @CsvSource({
    "UNREGISTERED, UNREGISTERED",
    "INVALID_ARGUMENT, REJECTED",
    "SENDER_ID_MISMATCH, REJECTED",
    "THIRD_PARTY_AUTH_ERROR, REJECTED",
    "QUOTA_EXCEEDED, TRANSIENT",
    "UNAVAILABLE, TRANSIENT",
    "INTERNAL, TRANSIENT"
  })
  void send_errorDeFcm_seClasificaParaInvalidarDescartarOReintentar(
      MessagingErrorCode code, PushResult.Outcome expected) {
    FirebaseMessagingException error = mock(FirebaseMessagingException.class);
    when(error.getMessagingErrorCode()).thenReturn(code);
    FcmPushSender sender =
        new FcmPushSender(message -> {
          throw error;
        });

    PushResult result = sender.send(MESSAGE);

    assertThat(result.outcome()).isEqualTo(expected);
    assertThat(result.errorCode()).isEqualTo(code.name());
  }

  @Test
  void send_errorSinCodigo_esTransitorio() {
    FirebaseMessagingException error = mock(FirebaseMessagingException.class);
    FcmPushSender sender =
        new FcmPushSender(message -> {
          throw error;
        });

    assertThat(sender.send(MESSAGE).outcome()).isEqualTo(PushResult.Outcome.TRANSIENT);
    assertThat(sender.send(MESSAGE).errorCode()).isEqualTo("UNKNOWN");
  }

  @Test
  void toFcm_prioridadNormalYAlta_construyeElMensajeDeDatos() {
    assertThat(FcmPushSender.toFcm(MESSAGE)).isNotNull();
    assertThat(
            FcmPushSender.toFcm(
                new PushMessage("t", Map.of("type", "BATTERY_LOW"), false, "c:BATTERY_LOW")))
        .isNotNull();
    assertThat(new LogPushSender().send(MESSAGE).outcome()).isEqualTo(PushResult.Outcome.SENT);
  }
}
