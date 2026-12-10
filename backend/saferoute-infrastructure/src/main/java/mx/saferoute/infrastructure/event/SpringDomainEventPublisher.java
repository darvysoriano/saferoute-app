package mx.saferoute.infrastructure.event;

import java.util.List;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.domain.common.DomainEvent;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Publica los eventos de dominio como eventos de aplicación de Spring. Los manejadores que
 * programan tareas (p. ej., el borrado de datos al pedir la eliminación de la cuenta) los escuchan.
 */
public final class SpringDomainEventPublisher implements DomainEventPublisher {

  private final ApplicationEventPublisher applicationEventPublisher;

  public SpringDomainEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
    this.applicationEventPublisher = applicationEventPublisher;
  }

  @Override
  public void publish(List<DomainEvent> events) {
    events.forEach(applicationEventPublisher::publishEvent);
  }
}
