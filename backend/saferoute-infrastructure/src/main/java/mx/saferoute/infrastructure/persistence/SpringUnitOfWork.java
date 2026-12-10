package mx.saferoute.infrastructure.persistence;

import java.util.function.Supplier;
import mx.saferoute.application.port.UnitOfWork;
import org.springframework.transaction.support.TransactionTemplate;

/** Frontera transaccional de los casos de uso sobre la transacción de Spring. */
public final class SpringUnitOfWork implements UnitOfWork {

  private final TransactionTemplate transactionTemplate;

  public SpringUnitOfWork(TransactionTemplate transactionTemplate) {
    this.transactionTemplate = transactionTemplate;
  }

  @Override
  @SuppressWarnings("NullAway")
  public <T> T inTransaction(Supplier<T> work) {
    return transactionTemplate.execute(status -> work.get());
  }
}
