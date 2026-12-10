package mx.saferoute.domain.common;

import java.time.Instant;

/**
 * Hecho del dominio ya ocurrido. Los agregados los registran y la capa de aplicación los publica
 * después de confirmar la transacción (tareas, notificaciones, canal en tiempo real).
 */
public interface DomainEvent {

  Instant occurredAt();
}
