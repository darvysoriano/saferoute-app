package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import mx.saferoute.application.dto.PreferenceView;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.Guardian;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Preferencias de aviso globales y por destino (RF-053, RF-054). */
class PreferenceServiceTest {

  private final FamilyServiceFakes fakes = FamilyServiceFakes.create();
  private final PreferenceService service = fakes.preferenceService();

  @Test
  @Tag("RF-054")
  void preferences_sinGuardar_todasActivasYPrioridadPorDefecto() {
    Guardian laura = fakes.guardian("Laura");

    List<PreferenceView> views = service.preferences(laura.id());

    assertThat(views).hasSize(PreferenceService.CONFIGURABLE_TYPES.size());
    assertThat(views)
        .allMatch(view -> view.isEnabled() && view.isDefault() && view.destinationId() == null);
    assertThat(views)
        .filteredOn(PreferenceView::isPriority)
        .extracting(PreferenceView::eventType)
        .containsExactlyInAnyOrder(
            SafetyEventType.DEPARTURE,
            SafetyEventType.NO_ARRIVAL,
            SafetyEventType.PERMISSION_REVOKED);
    assertThat(PreferenceService.CONFIGURABLE_TYPES).doesNotContain(SafetyEventType.LOCATION_QUERY);
  }

  @Test
  @Tag("RF-053")
  void update_globalYPorDestino_guardaYReemplaza() {
    FamilyServiceFakes.Scenario scenario = fakes.scenarioWithDestination();
    DestinationId school = scenario.destinationId();

    service
        .update(
            scenario.guardian().id(),
            List.of(
                new PreferenceService.PreferenceChange(null, SafetyEventType.ARRIVAL, false, false),
                new PreferenceService.PreferenceChange(
                    school, SafetyEventType.DEPARTURE, true, false)))
        .orElseThrow();
    List<PreferenceView> views =
        service
            .update(
                scenario.guardian().id(),
                List.of(
                    new PreferenceService.PreferenceChange(
                        null, SafetyEventType.ARRIVAL, true, true)))
            .orElseThrow();

    PreferenceView arrival =
        views.stream()
            .filter(v -> v.destinationId() == null && v.eventType() == SafetyEventType.ARRIVAL)
            .findFirst()
            .orElseThrow();
    assertThat(arrival.isEnabled()).isTrue();
    assertThat(arrival.isPriority()).isTrue();
    assertThat(arrival.isDefault()).isFalse();
    assertThat(views.getLast().destinationId()).isEqualTo(school);
    assertThat(views.getLast().isPriority()).isFalse();
    assertThat(fakes.preferences.stored).hasSize(2);
  }

  @Test
  @Tag("RF-053")
  void update_entradasInvalidasODestinoAjeno_falla() {
    Guardian laura = fakes.guardian("Laura");
    Guardian jorge = fakes.guardian("Jorge");
    FamilyServiceFakes.Scenario scenario = fakes.scenarioWithDestination();

    assertThat(service.update(laura.id(), List.of()).error().code()).isEqualTo("VAL-001");
    assertThat(
            service
                .update(
                    laura.id(),
                    List.of(
                        new PreferenceService.PreferenceChange(
                            null, SafetyEventType.LOCATION_QUERY, true, false)))
                .error()
                .code())
        .isEqualTo("VAL-001");
    assertThat(
            service
                .update(
                    laura.id(),
                    List.of(new PreferenceService.PreferenceChange(null, null, true, false)))
                .error()
                .code())
        .isEqualTo("VAL-001");
    var twice = new PreferenceService.PreferenceChange(null, SafetyEventType.ARRIVAL, true, false);
    assertThat(service.update(laura.id(), List.of(twice, twice)).error().code())
        .isEqualTo("VAL-001");
    assertThat(
            service
                .update(
                    jorge.id(),
                    List.of(
                        new PreferenceService.PreferenceChange(
                            scenario.destinationId(), SafetyEventType.ARRIVAL, true, false)))
                .error()
                .code())
        .isEqualTo("DST-001");
    assertThat(
            service
                .update(
                    jorge.id(),
                    List.of(
                        new PreferenceService.PreferenceChange(
                            new DestinationId(java.util.UUID.randomUUID()),
                            SafetyEventType.ARRIVAL,
                            true,
                            false)))
                .error()
                .code())
        .isEqualTo("DST-001");
  }
}
