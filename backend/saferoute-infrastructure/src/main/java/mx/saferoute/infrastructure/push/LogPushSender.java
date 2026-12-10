package mx.saferoute.infrastructure.push;

import java.util.UUID;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.application.port.PushSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Envío simulado para desarrollo sin credenciales de Firebase (saferoute.push.provider=log, SDD
 * §10.6): registra el tipo de aviso y lo da por enviado. No registra el token ni los
 * identificadores (RNF-SEG-08).
 */
public final class LogPushSender implements PushSender {

  private static final Logger LOG = LoggerFactory.getLogger(LogPushSender.class);

  @Override
  public PushResult send(PushMessage message) {
    LOG.info(
        "Push simulado: tipo={} prioridadAlta={}",
        message.data().get("type"),
        message.isHighPriority());
    return PushResult.sent("log-" + UUID.randomUUID());
  }
}
