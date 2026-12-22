package mx.saferoute.api.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Ejemplos del contrato OpenAPI (ETS §3), versionados en {@value #RESOURCE} y agregados al
 * documento que genera springdoc. Cada entrada se identifica por operationId y lleva, según la
 * operación, el cuerpo de la petición, el de la respuesta exitosa por código HTTP y ejemplos de
 * error por código del catálogo. Una entrada que no corresponde a una operación, a una respuesta o
 * a un cuerpo del documento detiene la generación: un ejemplo nunca queda huérfano.
 * OpenApiExamplesTest verifica que cada ejemplo se deserialice en su DTO y cumpla sus reglas.
 */
final class OpenApiExamples {

  static final String RESOURCE = "openapi/examples.json";
  static final String JSON = "application/json";
  static final String PROBLEM_JSON = "application/problem+json";
  static final String DEFAULT_RESPONSE = "default";

  private OpenApiExamples() {}

  /** Ejemplos de una operación; cada parte es opcional. */
  record ExampleSet(
      @Nullable Object request,
      @Nullable Map<String, Object> responses,
      @Nullable Map<String, Map<String, Object>> errors) {}

  /** Lee los ejemplos versionados, en el orden del archivo. */
  static Map<String, ExampleSet> load() {
    try (InputStream input = OpenApiExamples.class.getClassLoader().getResourceAsStream(RESOURCE)) {
      if (input == null) {
        throw new IllegalStateException("No se encontró el recurso " + RESOURCE);
      }
      return JsonMapper.builder()
          .build()
          .readValue(input, new TypeReference<LinkedHashMap<String, ExampleSet>>() {});
    } catch (IOException e) {
      throw new UncheckedIOException("No se pudo leer " + RESOURCE, e);
    }
  }

  /** Agrega los ejemplos al documento; requiere que ya exista la respuesta de error común. */
  static void apply(OpenAPI openApi) {
    Map<String, Operation> operations = new HashMap<>();
    openApi
        .getPaths()
        .values()
        .forEach(path ->
            path.readOperations()
                .forEach(operation -> operations.put(operation.getOperationId(), operation)));
    load()
        .forEach((operationId, examples) -> {
          Operation operation = operations.get(operationId);
          if (operation == null) {
            throw new IllegalStateException("Ejemplo de una operación inexistente: " + operationId);
          }
          if (examples.request() != null) {
            Content content =
                operation.getRequestBody() == null ? null : operation.getRequestBody().getContent();
            mediaType(content, JSON, operationId + " (petición)").setExample(examples.request());
          }
          if (examples.responses() != null) {
            examples
                .responses()
                .forEach((status, body) ->
                    mediaType(
                            response(operation, status, operationId),
                            JSON,
                            operationId + " " + status)
                        .setExample(body));
          }
          if (examples.errors() != null) {
            MediaType problem =
                mediaType(
                    response(operation, DEFAULT_RESPONSE, operationId),
                    PROBLEM_JSON,
                    operationId + " (errores)");
            examples
                .errors()
                .forEach((code, body) ->
                    problem.addExamples(
                        code,
                        new Example().summary(String.valueOf(body.get("title"))).value(body)));
          }
        });
  }

  private static @Nullable Content response(
      Operation operation, String status, String operationId) {
    ApiResponse response = operation.getResponses().get(status);
    if (response == null) {
      throw new IllegalStateException(
          "La operación " + operationId + " no documenta la respuesta " + status);
    }
    return response.getContent();
  }

  private static MediaType mediaType(@Nullable Content content, String type, String where) {
    MediaType mediaType = content == null ? null : content.get(type);
    if (mediaType == null) {
      throw new IllegalStateException("Sin cuerpo " + type + " para el ejemplo de " + where);
    }
    return mediaType;
  }
}
