package mx.saferoute.application.port;

/**
 * Envío de mensajes de datos al proveedor de push (SDD §10.6): FCM o, sin credenciales, un registro
 * en el log.
 */
public interface PushSender {

  PushResult send(PushMessage message);
}
