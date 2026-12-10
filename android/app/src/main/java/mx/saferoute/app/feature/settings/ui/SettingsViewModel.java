package mx.saferoute.app.feature.settings.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.AccountRepository;
import mx.saferoute.app.core.account.Preference;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.feature.auth.ui.CredentialRules;
import mx.saferoute.app.shared.ui.ErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Ajustes: nombre visible, verificación del correo, preferencias de aviso (RF-053, RF-054), cierre
 * de sesión y eliminación de la cuenta (RF-006).
 */
@HiltViewModel
public class SettingsViewModel extends ViewModel {

  private final AccountRepository account;
  private final AppExecutors executors;
  private final MutableLiveData<SettingsUiState> state = new MutableLiveData<>(SettingsUiState.INITIAL);

  @Inject
  public SettingsViewModel(AccountRepository account, AppExecutors executors) {
    this.account = account;
    this.executors = executors;
  }

  public LiveData<SettingsUiState> state() {
    return state;
  }

  public void load() {
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<Profile> profile = account.profile();
      Outcome<List<Preference>> preferences = account.preferences();
      update(now -> {
        if (preferences.value() == null) {
          return now.failed(ErrorMessages.of(preferences));
        }
        return now.loaded(profile.value(), preferences.value());
      });
    });
  }

  /** Cambia un tipo de aviso; la lista vuelve del servidor con el valor guardado. */
  public void change(Preference preference) {
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<List<Preference>> outcome = account.updatePreferences(List.of(preference));
      update(now ->
          outcome.value() != null
              ? now.loaded(null, outcome.value())
              : now.failed(ErrorMessages.of(outcome)));
    });
  }

  /** Devuelve el error de validación o nulo si se envió. */
  public @Nullable Integer rename(String displayName) {
    if (!CredentialRules.isValidName(displayName)) {
      return R.string.field_name_invalid;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      Outcome<Profile> outcome = account.updateDisplayName(displayName);
      update(now ->
          outcome.value() != null
              ? now.loaded(outcome.value(), now.preferences())
              : now.failed(ErrorMessages.of(outcome)));
    });
    return null;
  }

  public void resendVerification() {
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.resendVerification();
      update(now ->
          outcome.isSuccess()
              ? now.informed(R.string.settings_verification_sent)
              : now.failed(ErrorMessages.of(outcome)));
    });
  }

  public void signOut() {
    executors.io().execute(account::logout);
  }

  /** RF-006: pide la contraseña para reautenticarse; al terminar, la sesión se cierra sola. */
  public void deleteAccount(String password) {
    if (password.isEmpty()) {
      state.setValue(current().failed(R.string.field_required));
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.deleteAccount(password);
      if (!outcome.isSuccess()) {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
  }

  private void update(UnaryOperator<SettingsUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private SettingsUiState current() {
    SettingsUiState value = state.getValue();
    return value == null ? SettingsUiState.INITIAL : value;
  }
}
