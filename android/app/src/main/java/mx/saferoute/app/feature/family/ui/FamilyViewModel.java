package mx.saferoute.app.feature.family.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.feature.family.data.FamilyRepository;
import mx.saferoute.app.shared.ui.ErrorMessages;

/** Tutores del grupo activo, nombre del grupo (RF-010), invitación (RF-011) y revocación (RF-012). */
@HiltViewModel
public class FamilyViewModel extends ViewModel {

  private final FamilyRepository repository;
  private final SessionManager session;
  private final AppExecutors executors;
  private final MutableLiveData<FamilyUiState> state = new MutableLiveData<>(FamilyUiState.INITIAL);

  @Inject
  public FamilyViewModel(FamilyRepository repository, SessionManager session, AppExecutors executors) {
    this.repository = repository;
    this.session = session;
    this.executors = executors;
  }

  public LiveData<FamilyUiState> state() {
    return state;
  }

  public void load() {
    String groupId = session.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> reload(groupId));
  }

  public void invite() {
    String groupId = session.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = repository.invite(groupId);
      update(now ->
          outcome.value() != null ? now.invited(outcome.value()) : now.failed(ErrorMessages.of(outcome)));
    });
  }

  /** RF-010: solo el tutor principal ve la acción; el servidor lo vuelve a verificar. */
  public void rename(String name) {
    String groupId = session.familyGroupId();
    if (groupId == null || name.isBlank()) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = repository.rename(groupId, name);
      if (outcome.isSuccess()) {
        reload(groupId);
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
  }

  public void inviteShown() {
    state.setValue(current().inviteShown());
  }

  public void revoke(String guardianId) {
    String groupId = session.familyGroupId();
    if (groupId == null) {
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = repository.revoke(groupId, guardianId);
      if (outcome.isSuccess()) {
        reload(groupId);
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
  }

  private void reload(String groupId) {
    var outcome = repository.group(groupId);
    var current = session.session();
    update(now -> {
      if (outcome.value() == null) {
        return now.failed(ErrorMessages.of(outcome));
      }
      boolean isOwner =
          current != null && outcome.value().ownerGuardianId().equals(current.guardianId());
      return now.loaded(outcome.value(), isOwner);
    });
  }

  private void update(UnaryOperator<FamilyUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private FamilyUiState current() {
    FamilyUiState value = state.getValue();
    return value == null ? FamilyUiState.INITIAL : value;
  }
}
