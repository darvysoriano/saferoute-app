package mx.saferoute.api.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;

/**
 * Marca como obligatorios ({@code required}) los campos de los esquemas de respuesta que el DTO no
 * declara {@code @Nullable} (paquetes {@code @NullMarked}, JSpecify). springdoc no lo deduce por sí
 * mismo, y sin ello todo campo de una respuesta parecía opcional. Un campo fuera de {@code
 * required} puede venir {@code null}. Los esquemas que ya tienen {@code required} son de petición:
 * lo derivan de Bean Validation y no se tocan.
 */
final class ResponseSchemaRequirements {

  private static final String API_PACKAGE = "mx.saferoute.api";

  private ResponseSchemaRequirements() {}

  /** Aplica la regla a los records que devuelven los métodos de los controladores. */
  static void apply(OpenAPI openApi, Collection<Method> handlerMethods) {
    Set<Class<?>> records = new LinkedHashSet<>();
    handlerMethods.forEach(method -> collect(method.getGenericReturnType(), records));
    @SuppressWarnings("rawtypes")
    Map<String, Schema> schemas = openApi.getComponents().getSchemas();
    for (Class<?> record : records) {
      String name = schemaName(record);
      Schema<?> schema = schemas == null ? null : schemas.get(name);
      if (schema == null) {
        throw new IllegalStateException(
            "Sin esquema " + name + " en el documento para la respuesta " + record.getName());
      }
      if (schema.getRequired() == null || schema.getRequired().isEmpty()) {
        List<String> required =
            Arrays.stream(record.getRecordComponents())
                .filter(component -> !isNullable(component))
                .map(RecordComponent::getName)
                .toList();
        schema.setRequired(required.isEmpty() ? null : required);
      }
    }
  }

  static boolean isNullable(RecordComponent component) {
    return component.getAnnotatedType().isAnnotationPresent(Nullable.class);
  }

  /** Nombre del esquema: el de {@code @Schema(name)} o el nombre simple del record. */
  static String schemaName(Class<?> record) {
    io.swagger.v3.oas.annotations.media.Schema annotation =
        record.getAnnotation(io.swagger.v3.oas.annotations.media.Schema.class);
    return annotation != null && !annotation.name().isEmpty()
        ? annotation.name()
        : record.getSimpleName();
  }

  /** Recorre ResponseEntity, colecciones y componentes hasta los records del API. */
  private static void collect(Type type, Set<Class<?>> records) {
    if (type instanceof ParameterizedType parameterized) {
      if (parameterized.getRawType() == ResponseEntity.class
          || parameterized.getRawType() instanceof Class<?> raw
              && Collection.class.isAssignableFrom(raw)) {
        Arrays.stream(parameterized.getActualTypeArguments()).forEach(arg -> collect(arg, records));
      }
      return;
    }
    if (type instanceof Class<?> clazz
        && clazz.isRecord()
        && clazz.getPackageName().startsWith(API_PACKAGE)
        && records.add(clazz)) {
      for (RecordComponent component : clazz.getRecordComponents()) {
        collect(component.getGenericType(), records);
      }
    }
  }
}
