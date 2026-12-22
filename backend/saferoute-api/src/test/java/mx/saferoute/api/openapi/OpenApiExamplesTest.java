package mx.saferoute.api.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import mx.saferoute.domain.error.ErrorCategory;
import mx.saferoute.domain.error.ErrorDefinition;
import mx.saferoute.domain.error.Errors;
import org.assertj.core.api.SoftAssertions;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

/**
 * Los ejemplos del contrato (openapi/examples.json) son válidos frente al código: cada petición se
 * deserializa en el DTO del controlador y cumple sus validaciones, cada respuesta se deserializa
 * completa en el tipo que devuelve la operación con el código HTTP que esta responde, y cada error
 * coincide con el catálogo Errors. No requiere Docker: no levanta el contexto de Spring.
 */
class OpenApiExamplesTest {

  private static final String CONTROLLER_PACKAGE = "mx.saferoute.api.controller";
  private static final String PROBLEM_TYPE_BASE = "https://api.saferoute.example/errors/";
  private static final Set<String> PROBLEM_FIELDS =
      Set.of("type", "title", "status", "detail", "instance", "code", "correlationId", "errors");

  private static final JsonMapper REQUEST_MAPPER =
      JsonMapper.builder()
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
          .build();

  /** Una respuesta de ejemplo muestra todos los campos, también los nulos. */
  private static final JsonMapper RESPONSE_MAPPER =
      REQUEST_MAPPER
          .rebuild()
          .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
          .build();

  private static ValidatorFactory validatorFactory;
  private static Validator validator;
  private static Map<String, Method> operations;
  private static Map<String, OpenApiExamples.ExampleSet> examples;

  @BeforeAll
  static void setUp() throws ClassNotFoundException {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
    operations = operationsById();
    examples = OpenApiExamples.load();
  }

  @AfterAll
  static void tearDown() {
    validatorFactory.close();
  }

  @Test
  void examples_operacionConCuerpo_tieneEjemploDePeticionYDeRespuesta() {
    SoftAssertions softly = new SoftAssertions();
    operations.forEach((operationId, method) -> {
      OpenApiExamples.ExampleSet set = examples.get(operationId);
      if (requestBodyType(method) != null) {
        softly
            .assertThat(set != null && set.request() != null)
            .as("%s: falta el ejemplo de la petición", operationId)
            .isTrue();
      }
      if (responseBodyType(method) != null) {
        softly
            .assertThat(set != null && set.responses() != null)
            .as("%s: falta el ejemplo de la respuesta", operationId)
            .isTrue();
      }
    });
    softly.assertAll();
  }

  @Test
  void examples_entradaDeOperacionInexistenteOSinCuerpo_noSeAdmite() {
    SoftAssertions softly = new SoftAssertions();
    examples.forEach((operationId, set) -> {
      Method method = operations.get(operationId);
      softly.assertThat(method).as("%s: no es un operationId del API", operationId).isNotNull();
      if (method == null) {
        return;
      }
      if (set.request() != null) {
        softly
            .assertThat(requestBodyType(method))
            .as("%s: la operación no recibe cuerpo", operationId)
            .isNotNull();
      }
      if (set.responses() != null) {
        softly
            .assertThat(responseBodyType(method))
            .as("%s: la operación no devuelve cuerpo", operationId)
            .isNotNull();
      }
    });
    softly.assertAll();
  }

  @Test
  void examples_peticion_seDeserializaEnElDtoYCumpleSusValidaciones() {
    SoftAssertions softly = new SoftAssertions();
    examples.forEach((operationId, set) -> {
      Method method = operations.get(operationId);
      Class<?> type = method == null ? null : requestBodyType(method);
      if (set.request() == null || type == null) {
        return;
      }
      try {
        Object request = REQUEST_MAPPER.convertValue(set.request(), type);
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        softly
            .assertThat(violations)
            .as("%s: la petición de ejemplo no pasa las validaciones de %s", operationId, type)
            .isEmpty();
      } catch (RuntimeException e) {
        softly.fail("%s: la petición no corresponde a %s: %s", operationId, type, e.getMessage());
      }
    });
    softly.assertAll();
  }

  @Test
  void examples_respuesta_usaElCodigoDeLaOperacionYSeDeserializaCompleta() {
    SoftAssertions softly = new SoftAssertions();
    examples.forEach((operationId, set) -> {
      Method method = operations.get(operationId);
      Type type = method == null ? null : responseBodyType(method);
      if (set.responses() == null || type == null) {
        return;
      }
      softly
          .assertThat(set.responses().keySet())
          .as("%s: código HTTP de la respuesta exitosa", operationId)
          .containsExactly(String.valueOf(successStatus(method)));
      set.responses()
          .values()
          .forEach(body -> {
            try {
              JavaType javaType = RESPONSE_MAPPER.getTypeFactory().constructType(type);
              Object response = RESPONSE_MAPPER.convertValue(body, javaType);
              assertNoMissingRequiredValues(softly, operationId, "", response);
            } catch (RuntimeException e) {
              softly.fail(
                  "%s: la respuesta no corresponde a %s: %s", operationId, type, e.getMessage());
            }
          });
    });
    softly.assertAll();
  }

  @Test
  void examples_error_coincideConElCatalogoYConLaRespuestaDelApi() throws IllegalAccessException {
    Map<String, ErrorDefinition> catalog = catalog();
    SoftAssertions softly = new SoftAssertions();
    examples.forEach((operationId, set) -> {
      if (set.errors() == null) {
        return;
      }
      set.errors()
          .forEach((code, problem) -> {
            String where = operationId + " " + code;
            ErrorDefinition error = catalog.get(code);
            softly.assertThat(error).as("%s: código fuera del catálogo Errors", where).isNotNull();
            if (error == null) {
              return;
            }
            softly.assertThat(problem.keySet()).as("%s: campos", where).isSubsetOf(PROBLEM_FIELDS);
            softly.assertThat(problem.get("code")).as("%s: code", where).isEqualTo(code);
            softly
                .assertThat(problem.get("type"))
                .as("%s: type", where)
                .isEqualTo(PROBLEM_TYPE_BASE + code);
            softly.assertThat(problem.get("title")).as("%s: title", where).isEqualTo(error.title());
            softly
                .assertThat(problem.get("status"))
                .as("%s: status", where)
                .isEqualTo(error.httpStatus());
            softly
                .assertThat(problem.get("correlationId"))
                .as("%s: correlationId", where)
                .isInstanceOf(String.class);
            if (error.category() == ErrorCategory.VALIDATION) {
              softly
                  .assertThat(problem.get("detail"))
                  .as("%s: detail de un error de validación", where)
                  .isEqualTo(error.description());
            } else {
              softly
                  .assertThat(problem)
                  .as("%s: solo los errores de validación exponen detail", where)
                  .doesNotContainKey("detail");
            }
          });
    });
    softly.assertAll();
  }

  @Test
  void examples_archivo_cubreLasOperacionesDelApi() {
    assertThat(operations).hasSizeGreaterThan(40);
    assertThat(examples).isNotEmpty();
  }

  /** operationId → método del controlador, leídos de las anotaciones @Operation. */
  private static Map<String, Method> operationsById() throws ClassNotFoundException {
    ClassPathScanningCandidateComponentProvider scanner =
        new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
    Map<String, Method> byId = new TreeMap<>();
    for (BeanDefinition definition : scanner.findCandidateComponents(CONTROLLER_PACKAGE)) {
      Class<?> controller = Class.forName(definition.getBeanClassName());
      for (Method method : controller.getDeclaredMethods()) {
        io.swagger.v3.oas.annotations.Operation operation =
            method.getAnnotation(io.swagger.v3.oas.annotations.Operation.class);
        if (operation != null && Modifier.isPublic(method.getModifiers())) {
          Method previous = byId.put(operation.operationId(), method);
          assertThat(previous).as("operationId repetido: %s", operation.operationId()).isNull();
        }
      }
    }
    return byId;
  }

  private static @Nullable Class<?> requestBodyType(Method method) {
    for (var parameter : method.getParameters()) {
      if (parameter.isAnnotationPresent(RequestBody.class)) {
        return parameter.getType();
      }
    }
    return null;
  }

  /**
   * Tipo del cuerpo de la respuesta, sin ResponseEntity; nulo si la operación no devuelve cuerpo.
   */
  private static @Nullable Type responseBodyType(Method method) {
    Type type = method.getGenericReturnType();
    if (type instanceof ParameterizedType parameterized
        && parameterized.getRawType() == ResponseEntity.class) {
      type = parameterized.getActualTypeArguments()[0];
    }
    return type == void.class || type == Void.class ? null : type;
  }

  private static int successStatus(Method method) {
    ResponseStatus status = method.getAnnotation(ResponseStatus.class);
    return status == null ? 200 : status.value().value();
  }

  /** Recorre los records del API: un componente sin @Nullable no puede venir nulo. */
  private static void assertNoMissingRequiredValues(
      SoftAssertions softly, String operationId, String path, @Nullable Object value) {
    if (value instanceof Collection<?> items) {
      int index = 0;
      for (Object item : items) {
        assertNoMissingRequiredValues(softly, operationId, path + "[" + index++ + "]", item);
      }
      return;
    }
    if (value == null
        || !value.getClass().isRecord()
        || !value.getClass().getPackageName().startsWith("mx.saferoute")) {
      return;
    }
    for (RecordComponent component : value.getClass().getRecordComponents()) {
      Object child;
      try {
        child = component.getAccessor().invoke(value);
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException(e);
      }
      String childPath = path.isEmpty() ? component.getName() : path + "." + component.getName();
      boolean isNullable = component.getAnnotatedType().isAnnotationPresent(Nullable.class);
      if (child == null && !isNullable) {
        softly.fail("%s: %s es obligatorio en la respuesta y viene nulo", operationId, childPath);
      }
      assertNoMissingRequiredValues(softly, operationId, childPath, child);
    }
  }

  /** Códigos del catálogo, leídos de las constantes de cada grupo de Errors. */
  private static Map<String, ErrorDefinition> catalog() throws IllegalAccessException {
    Map<String, ErrorDefinition> byCode = new HashMap<>();
    for (Class<?> group : Errors.class.getDeclaredClasses()) {
      for (var field : group.getDeclaredFields()) {
        if (field.getType() == ErrorDefinition.class && Modifier.isStatic(field.getModifiers())) {
          ErrorDefinition error = (ErrorDefinition) field.get(null);
          byCode.put(error.code(), error);
        }
      }
    }
    return byCode;
  }
}
