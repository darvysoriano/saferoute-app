package mx.saferoute.app.feature.auth.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.AccountRepository;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.shared.ui.ErrorMessages;

/** Aplica los enlaces del correo: verificación (RF-003) y nueva contraseña (RF-004). */
@HiltViewModel
public class AccountLinkViewModel extends ViewModel {

  private final AccountRepository account;
  private final AppExecutors executors;
  private final MutableLiveData<AccountLinkUiState> state =
      new MutableLiveData<>(AccountLinkUiState.IDLE);
  private boolean isVerificationStarted;

  @Inject
  public AccountLinkViewModel(AccountRepository account, AppExecutors executors) {
    this.account = account;
    this.executors = executors;
  }

  public LiveData<AccountLinkUiState> state() {
    return state;
  }

  /** RF-003: se aplica una sola vez al abrir el enlace, aunque la pantalla se recree. */
  public void verifyEmail(String token) {
    if (isVerificationStarted) {
      return;
    }
    isVerificationStarted = true;
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.verifyEmail(token);
      update(now ->
          outcome.isSuccess()
              ? now.done(R.string.link_email_verified)
              : now.failed(ErrorMessages.of(outcome)));
    });
  }

  /** RF-004: misma regla de contraseña que el registro (RF-005). */
  public void resetPassword(String token, String password) {
    if (!CredentialRules.isValidPassword(password)) {
      state.setValue(current().invalidPassword(R.string.field_password_rule));
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.resetPassword(token, password);
      update(now ->
          outcome.isSuccess()
              ? now.done(R.string.link_password_changed)
              : now.failed(ErrorMessages.of(outcome)));
    });
  }

  private void update(UnaryOperator<AccountLinkUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private AccountLinkUiState current() {
    AccountLinkUiState value = state.getValue();
    return value == null ? AccountLinkUiState.IDLE : value;
  }
}
