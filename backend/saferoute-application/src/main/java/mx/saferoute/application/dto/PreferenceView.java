package mx.saferoute.application.dto;

import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import org.jspecify.annotations.Nullable;

/**
 * Preferencia efectiva de un tipo de aviso (RF-053, RF-054): global si {@code destinationId} es
 * nulo. {@code isDefault} indica que el tutor no la ha cambiado.
 */
public record PreferenceView(
    @Nullable DestinationId destinationId,
    SafetyEventType eventType,
    boolean isEnabled,
    boolean isPriority,
    boolean isDefault) {}
