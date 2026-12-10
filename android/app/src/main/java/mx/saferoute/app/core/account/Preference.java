package mx.saferoute.app.core.account;

import org.jspecify.annotations.Nullable;

/** Preferencia de un tipo de aviso, global si {@code destinationId} es nulo (RF-053, RF-054). */
public record Preference(
    @Nullable String destinationId,
    String eventType,
    boolean isEnabled,
    boolean isPriority,
    boolean isDefault) {

  public Preference withEnabled(boolean enabled) {
    return new Preference(destinationId, eventType, enabled, isPriority, false);
  }

  public Preference withPriority(boolean priority) {
    return new Preference(destinationId, eventType, isEnabled, priority, false);
  }
}
