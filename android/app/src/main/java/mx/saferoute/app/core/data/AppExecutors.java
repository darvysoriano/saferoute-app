package mx.saferoute.app.core.data;

import java.util.concurrent.Executor;

/**
 * Hilos de la app: {@code io} para red y base de datos, {@code main} para publicar el estado. Las
 * pruebas usan ejecutores directos para correr todo en el hilo de la prueba.
 */
public record AppExecutors(Executor io, Executor main) {

  /** Ejecuta todo en el hilo que llama (pruebas). */
  public static AppExecutors direct() {
    Executor direct = Runnable::run;
    return new AppExecutors(direct, direct);
  }
}
