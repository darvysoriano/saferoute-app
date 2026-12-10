package mx.saferoute.app.core.network;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import okhttp3.ResponseBody;
import org.jspecify.annotations.Nullable;
import retrofit2.Call;
import retrofit2.Response;

/** Ejecución síncrona de llamadas Retrofit desde los repositorios (fuera del hilo principal). */
public final class ApiCalls {

  /** Código del catálogo de errores en un cuerpo problem+json (SDD §7.1). */
  private static final Pattern PROBLEM_CODE = Pattern.compile("\"code\"\\s*:\\s*\"([A-Z]{3}-\\d{3})\"");

  private ApiCalls() {}

  /** Cuerpo de una respuesta 2xx; cualquier otro estado lanza {@link RemoteException}. */
  public static <T> T execute(Call<T> call) throws IOException {
    Response<T> response = call.execute();
    T body = response.body();
    if (!response.isSuccessful() || body == null) {
      throw failure(response);
    }
    return body;
  }

  /** Para respuestas sin cuerpo (204/202): solo verifica el estado. */
  public static void executeEmpty(Call<?> call) throws IOException {
    Response<?> response = call.execute();
    if (!response.isSuccessful()) {
      throw failure(response);
    }
  }

  private static RemoteException failure(Response<?> response) {
    // Solo se extrae el código: el resto del cuerpo puede traer datos del usuario y no se registra.
    return new RemoteException(response.code(), "HTTP " + response.code(), problemCode(response.errorBody()));
  }

  static @Nullable String problemCode(@Nullable ResponseBody body) {
    if (body == null) {
      return null;
    }
    try {
      Matcher matcher = PROBLEM_CODE.matcher(body.string());
      return matcher.find() ? matcher.group(1) : null;
    } catch (IOException e) {
      return null;
    }
  }
}
