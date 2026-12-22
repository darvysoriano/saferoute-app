package mx.saferoute.api.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ObjectSchema;
import java.lang.reflect.Method;
import java.util.List;
import mx.saferoute.api.controller.dto.ChildResponse;
import mx.saferoute.api.controller.dto.DestinationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

/** Campos obligatorios de los esquemas de respuesta derivados de JSpecify (ETS §3.8, C-11). */
class ResponseSchemaRequirementsTest {

  /** Métodos con la forma de los controladores; solo importa su tipo de retorno. */
  @SuppressWarnings("unused")
  private static final class Handlers {
    ResponseEntity<List<ChildResponse>> children() {
      throw new UnsupportedOperationException();
    }

    DestinationResponse destination() {
      throw new UnsupportedOperationException();
    }
  }

  @Test
  void apply_respuestaEnResponseEntityYLista_marcaLosCamposNoNulables() throws Exception {
    OpenAPI openApi = document("ChildResponse");

    ResponseSchemaRequirements.apply(openApi, List.of(handler("children")));

    assertThat(openApi.getComponents().getSchemas().get("ChildResponse").getRequired())
        .containsExactlyInAnyOrder("childId", "familyGroupId", "displayName");
  }

  @Test
  void apply_recordAnidadoConNombreDeSchema_usaEseNombreYRecorreLosComponentes() throws Exception {
    OpenAPI openApi = document("DestinationResponse", "ScheduleResponse", "SyncStatus");

    ResponseSchemaRequirements.apply(openApi, List.of(handler("destination")));

    assertThat(openApi.getComponents().getSchemas().get("DestinationResponse").getRequired())
        .contains("destinationId", "schedules", "syncStatus", "createdAt")
        .doesNotContain("address");
    assertThat(openApi.getComponents().getSchemas().get("ScheduleResponse").getRequired())
        .contains("scheduleId", "windowStartTime")
        .doesNotContain("specificDate", "nextWindowStartsAt");
    assertThat(openApi.getComponents().getSchemas().get("SyncStatus").getRequired())
        .containsExactlyInAnyOrder("childId", "status");
  }

  @Test
  void apply_esquemaConRequiredDeValidacion_noLoModifica() throws Exception {
    OpenAPI openApi = document("ChildResponse");
    openApi.getComponents().getSchemas().get("ChildResponse").setRequired(List.of("displayName"));

    ResponseSchemaRequirements.apply(openApi, List.of(handler("children")));

    assertThat(openApi.getComponents().getSchemas().get("ChildResponse").getRequired())
        .containsExactly("displayName");
  }

  @Test
  void apply_respuestaSinEsquemaEnElDocumento_fallaConElNombre() throws Exception {
    OpenAPI openApi = document();

    assertThatThrownBy(
            () -> ResponseSchemaRequirements.apply(openApi, List.of(handler("children"))))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("ChildResponse");
  }

  private static Method handler(String name) throws NoSuchMethodException {
    return Handlers.class.getDeclaredMethod(name);
  }

  private static OpenAPI document(String... schemas) {
    Components components = new Components();
    for (String schema : schemas) {
      components.addSchemas(schema, new ObjectSchema());
    }
    return new OpenAPI().components(components);
  }
}
