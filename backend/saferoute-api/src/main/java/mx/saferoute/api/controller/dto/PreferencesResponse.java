package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import mx.saferoute.application.dto.PreferenceView;
import org.jspecify.annotations.Nullable;

/** Preferencias efectivas del tutor: una global por tipo y las propias de cada destino (RF-053). */
public record PreferencesResponse(List<Item> preferences) {

  @Schema(name = "PreferenceItem")
  public record Item(
      @Nullable UUID destinationId,
      String eventType,
      boolean isEnabled,
      boolean isPriority,
      boolean isDefault) {}

  public static PreferencesResponse from(List<PreferenceView> views) {
    return new PreferencesResponse(
        views.stream()
            .map(view ->
                new Item(
                    view.destinationId() == null ? null : view.destinationId().value(),
                    view.eventType().name(),
                    view.isEnabled(),
                    view.isPriority(),
                    view.isDefault()))
            .toList());
  }
}
