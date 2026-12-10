package mx.saferoute.app.feature.destinations.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.feature.children.data.Child;
import mx.saferoute.app.feature.children.data.ChildrenRepository;
import mx.saferoute.app.feature.destinations.data.Destination;
import mx.saferoute.app.feature.destinations.data.DestinationForm;
import mx.saferoute.app.feature.destinations.data.DestinationsRepository;
import mx.saferoute.app.shared.ui.ErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Destinos del grupo: lista, pausa y reanudación, eliminación (RF-025) y guardado desde el editor
 * (RF-020 a RF-024). La lista y el editor comparten este view model a nivel de actividad.
 */
@HiltViewModel
public class DestinationsViewModel extends ViewModel {

  private final DestinationsRepository destinations;
  private final ChildrenRepository children;
  private final CurrentFamilyGroup group;
  private final AppExecutors executors;
  private final MutableLiveData<DestinationsUiState> state = new MutableLiveData<>(DestinationsUiState.INITIAL);
  private final MutableLiveData<Boolean> saved = new MutableLiveData<>(false);

  @Inject
  public DestinationsViewModel(
      DestinationsRepository destinations,
      ChildrenRepository children,
      CurrentFamilyGroup group,
      AppExecutors executors) {
    this.destinations = destinations;
    this.children = children;
    this.group = group;
    this.executors = executors;
  }

  public LiveData<DestinationsUiState> state() {
    return state;
  }

  /** Verdadero tras guardar desde el editor; el editor se cierra y lo consume. */
  public LiveData<Boolean> saved() {
    return saved;
  }

  public void consumeSaved() {
    saved.setValue(false);
  }

  public void load() {
    String groupId = group.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> reload(groupId));
  }

  public void setPaused(Destination destination, boolean paused) {
    mutate(() -> destinations.setPaused(destination.destinationId(), paused));
  }

  public void delete(Destination destination) {
    mutate(() -> destinations.delete(destination.destinationId()));
  }

  /** Valida el formulario; si es válido lo envía y devuelve un mapa vacío. */
  public Map<DestinationForm.Field, DestinationForm.Problem> save(
      @Nullable String destinationId, DestinationForm form) {
    Map<DestinationForm.Field, DestinationForm.Problem> problems = form.validate();
    String groupId = group.familyGroupId();
    if (!problems.isEmpty() || groupId == null) {
      return problems;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<Destination> outcome = destinations.save(groupId, destinationId, form);
      if (outcome.isSuccess()) {
        executors.main().execute(() -> saved.setValue(true));
        reload(groupId);
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
    return problems;
  }

  private void mutate(java.util.function.Supplier<Outcome<?>> action) {
    String groupId = group.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<?> outcome = action.get();
      if (outcome.isSuccess()) {
        reload(groupId);
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
  }

  private void reload(String groupId) {
    Outcome<List<Destination>> list = destinations.destinations(groupId);
    Outcome<List<Child>> kids = children.children(groupId);
    update(now -> {
      if (list.value() == null) {
        return now.failed(ErrorMessages.of(list));
      }
      return now.loaded(list.value(), kids.value() == null ? now.children() : kids.value());
    });
  }

  private void update(UnaryOperator<DestinationsUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private DestinationsUiState current() {
    DestinationsUiState value = state.getValue();
    return value == null ? DestinationsUiState.INITIAL : value;
  }
}
