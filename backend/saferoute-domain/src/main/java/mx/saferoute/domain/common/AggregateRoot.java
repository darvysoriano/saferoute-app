package mx.saferoute.domain.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Raíz de agregado: única puerta de entrada para modificar el agregado y frontera de consistencia
 * transaccional. Acumula los eventos de dominio que produce cada operación.
 *
 * @param <I> tipo del identificador del agregado
 */
public abstract class AggregateRoot<I> {

  private final List<DomainEvent> pendingEvents = new ArrayList<>();

  public abstract I id();

  protected final void raise(DomainEvent event) {
    pendingEvents.add(Objects.requireNonNull(event, "event"));
  }

  /** Devuelve los eventos pendientes y los retira del agregado. */
  public final List<DomainEvent> pullDomainEvents() {
    List<DomainEvent> events = List.copyOf(pendingEvents);
    pendingEvents.clear();
    return events;
  }

  @Override
  public final boolean equals(Object other) {
    return other instanceof AggregateRoot<?> aggregate
        && getClass().equals(aggregate.getClass())
        && id().equals(aggregate.id());
  }

  @Override
  public final int hashCode() {
    return Objects.hash(getClass(), id());
  }
}
