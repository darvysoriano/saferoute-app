package mx.saferoute.application.port;

import java.util.List;
import mx.saferoute.domain.common.DomainEvent;

/** Publica los eventos de dominio después de confirmar la transacción que los produjo. */
public interface DomainEventPublisher {

  void publish(List<DomainEvent> events);
}
