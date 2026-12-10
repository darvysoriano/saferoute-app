package mx.saferoute.app.feature.destinations.ui;

import java.util.List;
import mx.saferoute.app.feature.children.data.Child;
import mx.saferoute.app.feature.destinations.data.Destination;
import org.jspecify.annotations.Nullable;

/** Lista de destinos y menores del grupo (para mostrar a quién aplica cada uno). */
public record DestinationsUiState(
    boolean isLoading, List<Destination> destinations, List<Child> children, @Nullable Integer error) {

  public static final DestinationsUiState INITIAL = new DestinationsUiState(false, List.of(), List.of(), null);

  public DestinationsUiState loading() {
    return new DestinationsUiState(true, destinations, children, null);
  }

  public DestinationsUiState loaded(List<Destination> newDestinations, List<Child> newChildren) {
    return new DestinationsUiState(false, List.copyOf(newDestinations), List.copyOf(newChildren), null);
  }

  public DestinationsUiState failed(int message) {
    return new DestinationsUiState(false, destinations, children, message);
  }

  /** Nombres de los menores asignados, separados por coma. */
  public String childNames(Destination destination) {
    return children.stream()
        .filter(child -> destination.childIds().contains(child.childId()))
        .map(Child::displayName)
        .reduce((a, b) -> a + ", " + b)
        .orElse("");
  }

  public @Nullable Destination find(String destinationId) {
    return destinations.stream().filter(d -> d.destinationId().equals(destinationId)).findFirst().orElse(null);
  }
}
