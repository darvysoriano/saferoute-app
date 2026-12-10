package mx.saferoute.app.core.network;

import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Reintento con espera creciente para peticiones idempotentes (GET, PUT, DELETE) ante un fallo de
 * red o una respuesta 502, 503 o 504. Las POST no se repiten aquí: las que deben reintentarse lo
 * hacen con WorkManager o con su identificador de idempotencia (eventos, RF-037).
 */
public final class RetryInterceptor implements Interceptor {

  static final int MAX_RETRIES = 2;
  static final long BASE_DELAY_MS = 300;

  private final long baseDelayMs;

  public RetryInterceptor() {
    this(BASE_DELAY_MS);
  }

  RetryInterceptor(long baseDelayMs) {
    this.baseDelayMs = baseDelayMs;
  }

  @Override
  public Response intercept(Chain chain) throws IOException {
    Request request = chain.request();
    if (!isIdempotent(request.method())) {
      return chain.proceed(request);
    }
    IOException lastError = null;
    for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
      if (attempt > 0) {
        sleep(baseDelayMs * (1L << (attempt - 1)));
      }
      try {
        Response response = chain.proceed(request);
        if (!isRetryable(response.code()) || attempt == MAX_RETRIES) {
          return response;
        }
        response.close();
      } catch (IOException e) {
        lastError = e;
      }
    }
    throw lastError != null ? lastError : new IOException("Sin respuesta");
  }

  static boolean isIdempotent(String method) {
    return "GET".equals(method) || "PUT".equals(method) || "DELETE".equals(method) || "HEAD".equals(method);
  }

  static boolean isRetryable(int code) {
    return code == 502 || code == 503 || code == 504;
  }

  private static void sleep(long millis) throws IOException {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Reintento interrumpido", e);
    }
  }
}
