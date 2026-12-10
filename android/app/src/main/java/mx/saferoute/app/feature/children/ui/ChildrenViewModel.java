package mx.saferoute.app.feature.children.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.Clock;
import java.time.Year;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.R;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.feature.children.data.Child;
import mx.saferoute.app.feature.children.data.ChildrenRepository;
import mx.saferoute.app.shared.ui.ErrorMessages;
import org.jspecify.annotations.Nullable;

/** Alta, edición, baja, código de vinculación y desvinculación (RF-014 a RF-016, RF-019). */
@HiltViewModel
public class ChildrenViewModel extends ViewModel {

  /** Año de nacimiento mínimo aceptado por el servidor. */
  static final int MIN_BIRTH_YEAR = 2000;

  private final ChildrenRepository repository;
  private final CurrentFamilyGroup group;
  private final AppExecutors executors;
  private final Clock clock;
  private final MutableLiveData<ChildrenUiState> state = new MutableLiveData<>(ChildrenUiState.INITIAL);

  @Inject
  public ChildrenViewModel(
      ChildrenRepository repository, CurrentFamilyGroup group, AppExecutors executors, Clock clock) {
    this.repository = repository;
    this.group = group;
    this.executors = executors;
    this.clock = clock;
  }

  public LiveData<ChildrenUiState> state() {
    return state;
  }

  public void load() {
    String groupId = group.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = repository.children(groupId);
      update(now ->
          outcome.value() != null ? now.withChildren(outcome.value()) : now.failed(ErrorMessages.of(outcome)));
    });
  }

  /**
   * Valida y guarda; devuelve el recurso del error de validación o nulo si se envió. El año es
   * opcional (vacío) y debe estar entre 2000 y el año actual.
   */
  public @Nullable Integer save(@Nullable String childId, String name, String birthYearText) {
    if (name.trim().isEmpty() || name.trim().length() > 50) {
      return R.string.field_name_invalid;
    }
    Integer birthYear = null;
    if (!birthYearText.isBlank()) {
      try {
        birthYear = Integer.parseInt(birthYearText.trim());
      } catch (NumberFormatException e) {
        return R.string.field_birth_year_invalid;
      }
      if (birthYear < MIN_BIRTH_YEAR || birthYear > Year.now(clock).getValue()) {
        return R.string.field_birth_year_invalid;
      }
    }
    String groupId = group.familyGroupId();
    if (groupId == null) {
      return R.string.dashboard_no_group;
    }
    Integer year = birthYear;
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<Child> outcome = repository.save(groupId, childId, name, year);
      if (outcome.isSuccess()) {
        reload(groupId);
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
    return null;
  }

  public void delete(String childId) {
    run(() -> repository.delete(childId));
  }

  public void unpair(String childId) {
    run(() -> repository.unpair(childId));
  }

  /** RF-015: código y QR para el teléfono del menor. */
  public void requestPairingCode(Child child) {
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = repository.pairingCode(child.childId());
      update(now ->
          outcome.value() != null
              ? now.withPairing(outcome.value(), child.displayName())
              : now.failed(ErrorMessages.of(outcome)));
    });
  }

  public void dismissPairing() {
    state.setValue(current().withPairing(null, null));
  }

  private void run(java.util.function.Supplier<Outcome<Boolean>> action) {
    String groupId = group.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<Boolean> outcome = action.get();
      if (outcome.isSuccess()) {
        reload(groupId);
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
  }

  private void reload(String groupId) {
    var outcome = repository.children(groupId);
    update(now ->
        outcome.value() != null ? now.withChildren(outcome.value()) : now.failed(ErrorMessages.of(outcome)));
  }

  private void update(UnaryOperator<ChildrenUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private ChildrenUiState current() {
    ChildrenUiState value = state.getValue();
    return value == null ? ChildrenUiState.INITIAL : value;
  }
}
