package mx.saferoute.api.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Documento OpenAPI 3.1 del API (SDD §7.1, ETS §3.1), generado por springdoc a partir de los
 * controladores. Se publica en /v3/api-docs solo en dev y qa; la copia versionada está en
 * docs/api/openapi.yaml y la prueba OpenApiDocumentTest verifica que coincida.
 */
@Configuration
public class OpenApiConfiguration {

  static final String BEARER_AUTH = "bearerAuth";
  static final String PROBLEM = "Problem";
  private static final String PROBLEM_JSON = OpenApiExamples.PROBLEM_JSON;

  @Bean
  OpenAPI safeRouteOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("SafeRoute API")
                .version("1.0.0")
                .description(
                    "API del tutor y del dispositivo del menor. Errores en"
                        + " application/problem+json con code y correlationId (catálogo en SDD"
                        + " §4.9). Fechas ISO 8601 en UTC; horas de horarios HH:mm locales de la"
                        + " zona del destino.")
                .license(new License().name("Propietario")))
        .servers(
            List.of(
                new Server()
                    .url("https://api.saferoute.example")
                    .description("Dominio pendiente (PT-06)"),
                new Server().url("http://10.0.2.2:8080").description("Local desde el emulador")))
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER_AUTH,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
  }

  /**
   * Toda operación documenta la respuesta de error común además de sus respuestas de éxito. El
   * esquema Problem se registra aquí: springdoc descarta los esquemas que ningún controlador
   * referencia. Después se agregan los ejemplos de {@link OpenApiExamples}, que necesitan la
   * respuesta de error ya creada, y los campos obligatorios de las respuestas ({@link
   * ResponseSchemaRequirements}); por eso van en el mismo customizer y no dependen del orden.
   */
  @Bean
  OpenApiCustomizer problemResponsesAndExamples(
      @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
    return openApi -> {
      openApi.getComponents().addSchemas(PROBLEM, problemSchema());
      openApi
          .getPaths()
          .values()
          .forEach(path ->
              path.readOperations()
                  .forEach(operation ->
                      operation
                          .getResponses()
                          .addApiResponse(
                              "default",
                              new ApiResponse()
                                  .description("Error con su código del catálogo")
                                  .content(
                                      new Content()
                                          .addMediaType(
                                              PROBLEM_JSON,
                                              new MediaType()
                                                  .schema(
                                                      new Schema<>()
                                                          .$ref(
                                                              "#/components/schemas/"
                                                                  + PROBLEM)))))));
      OpenApiExamples.apply(openApi);
      ResponseSchemaRequirements.apply(
          openApi,
          handlerMapping.getHandlerMethods().values().stream()
              .map(HandlerMethod::getMethod)
              .toList());
    };
  }

  @SuppressWarnings("rawtypes")
  private static Schema problemSchema() {
    Schema fieldError =
        new ObjectSchema()
            .addProperty("field", new StringSchema().example("radiusMeters"))
            .addProperty("message", new StringSchema().example("Entre 100 y 1000 metros"))
            .required(List.of("field", "message"));
    return new ObjectSchema()
        .description("Error en formato RFC 9457")
        .addProperty(
            "type",
            new StringSchema()
                .format("uri")
                .example("https://api.saferoute.example/errors/DST-002"))
        .addProperty("title", new StringSchema().example("Active destination limit reached"))
        .addProperty("status", new IntegerSchema().example(422))
        .addProperty("detail", new StringSchema().description("Solo en errores de validación"))
        .addProperty("code", new StringSchema().pattern("^[A-Z]{3}-\\d{3}$").example("DST-002"))
        .addProperty("correlationId", new StringSchema())
        .addProperty("errors", new ArraySchema().items(fieldError))
        .required(List.of("type", "title", "status", "code", "correlationId"));
  }
}
