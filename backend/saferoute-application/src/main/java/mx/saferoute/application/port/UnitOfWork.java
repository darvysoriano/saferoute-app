package mx.saferoute.application.port;

import java.util.function.Supplier;

/**
 * Frontera transaccional de un caso de uso: todo lo que ocurre dentro se confirma o se descarta
 * junto. Un {@code Result} fallido no revierte la transacción; solo una excepción lo hace.
 */
public interface UnitOfWork {

  <T> T inTransaction(Supplier<T> work);
}
