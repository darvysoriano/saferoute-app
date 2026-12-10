package mx.saferoute.domain.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ErrorsTest {

  private static List<ErrorDefinition> catalog() throws IllegalAccessException {
    List<ErrorDefinition> definitions = new ArrayList<>();
    for (Class<?> group : Errors.class.getDeclaredClasses()) {
      for (Field field : group.getDeclaredFields()) {
        if (Modifier.isStatic(field.getModifiers()) && field.getType() == ErrorDefinition.class) {
          definitions.add((ErrorDefinition) field.get(null));
        }
      }
    }
    return definitions;
  }

  @Test
  void errors_codigosDelCatalogo_sonUnicos() throws IllegalAccessException {
    List<String> codes = catalog().stream().map(ErrorDefinition::code).toList();

    assertThat(codes).isNotEmpty().doesNotHaveDuplicates();
  }

  @Test
  void errors_categoriaDeValidacion_respondeConEstadoDeErrorDelCliente()
      throws IllegalAccessException {
    assertThat(catalog())
        .filteredOn(error -> error.category() == ErrorCategory.VALIDATION)
        .allSatisfy(error -> assertThat(error.httpStatus()).isBetween(400, 499));
  }

  @Test
  void errors_soloIntegracionEInfraestructura_sonTransitorios() throws IllegalAccessException {
    assertThat(catalog())
        .filteredOn(ErrorDefinition::isTransient)
        .allSatisfy(error ->
            assertThat(error.category())
                .isIn(ErrorCategory.INTEGRATION, ErrorCategory.INFRASTRUCTURE));
  }

  @Test
  void withDescription_casoConcreto_conservaElCodigo() {
    ErrorDefinition detailed = Errors.Validation.INVALID_INPUT.withDescription("Radio inválido");

    assertThat(detailed.code()).isEqualTo("VAL-001");
    assertThat(detailed.description()).isEqualTo("Radio inválido");
  }
}
