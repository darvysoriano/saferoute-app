package mx.saferoute.app.feature.auth.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.AccountRepository;
import mx.saferoute.app.core.account.PrivacyNotice;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.shared.ui.ErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Inicio de sesión, registro, Google y recuperación de contraseña (RF-001, RF-002, RF-004, RF-005,
 * RF-060). Al
 * iniciar sesión, SessionManager avisa a MainActivity, que continúa el flujo.
 */
@HiltViewModel
public class AuthViewModel extends ViewModel {

  private final AccountRepository account;
  private final AppExecutors executors;
  private final MutableLiveData<AuthUiState> state = new MutableLiveData<>(AuthUiState.IDLE);

  @Inject
  public AuthViewModel(AccountRepository account, AppExecutors executors) {
    this.account = account;
    this.executors = executors;
  }

  public LiveData<AuthUiState> state() {
    return state;
  }

  /** Aviso vigente para el registro: su versión se envía como aceptada (RF-060). */
  public void loadNotice() {
    if (current().notice() != null) {
      return;
    }
    executors.io().execute(() -> {
      Outcome<PrivacyNotice> outcome = account.privacyNotice();
      update(now ->
          outcome.value() != null
              ? now.withNotice(outcome.value())
              : now.done(ErrorMessages.of(outcome), null));
    });
  }

  public void login(String email, String password) {
    Integer emailError = CredentialRules.isValidEmail(email) ? null : R.string.field_email_invalid;
    Integer passwordError = password.isEmpty() ? R.string.field_required : null;
    if (emailError != null || passwordError != null) {
      state.setValue(current().invalid(null, emailError, passwordError, null));
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.login(email, password);
      update(now -> now.done(outcome.isSuccess() ? null : ErrorMessages.of(outcome), null));
    });
  }

  public void register(String name, String email, String password, boolean isNoticeAccepted) {
    Integer nameError = CredentialRules.isValidName(name) ? null : R.string.field_name_invalid;
    Integer emailError = CredentialRules.isValidEmail(email) ? null : R.string.field_email_invalid;
    Integer passwordError =
        CredentialRules.isValidPassword(password) ? null : R.string.field_password_rule;
    PrivacyNotice notice = current().notice();
    Integer consentError = isNoticeAccepted && notice != null ? null : R.string.field_accept_notice;
    if (nameError != null || emailError != null || passwordError != null || consentError != null) {
      state.setValue(current().invalid(nameError, emailError, passwordError, consentError));
      return;
    }
    state.setValue(current().loading());
    String version = notice.version();
    executors.io().execute(() -> {
      var outcome = account.register(name, email, password, version);
      update(now -> now.done(outcome.isSuccess() ? null : ErrorMessages.of(outcome), null));
    });
  }

  /**
   * RF-002: inicia sesión con el ID token de Google. En modo registro y con el aviso aceptado se
   * envía su versión, que el servidor exige para crear la cuenta; si falta, responde PRV-001 y la
   * pantalla pasa a registro para que el usuario lo acepte.
   */
  public void signInWithGoogle(String idToken, boolean isNoticeAccepted) {
    PrivacyNotice notice = current().notice();
    String version = isNoticeAccepted && notice != null ? notice.version() : null;
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.signInWithGoogle(idToken, version);
      update(now -> {
        if (outcome.isSuccess()) {
          return now.done(null, null);
        }
        return now.done(
            "PRV-001".equals(outcome.problemCode())
                ? R.string.auth_google_needs_notice
                : ErrorMessages.of(outcome),
            null);
      });
    });
  }

  /** El selector de cuentas falló; si el usuario lo cerró no hay mensaje. */
  public void googleFailed(boolean isCancelled) {
    state.setValue(current().done(isCancelled ? null : R.string.auth_google_failed, null));
  }

  /** RF-004: el aviso es el mismo exista o no la cuenta. */
  public void forgotPassword(String email) {
    if (!CredentialRules.isValidEmail(email)) {
      state.setValue(current().invalid(null, R.string.field_email_invalid, null, null));
      return;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = account.forgotPassword(email);
      update(now ->
          outcome.isSuccess()
              ? now.done(null, R.string.auth_reset_sent)
              : now.done(ErrorMessages.of(outcome), null));
    });
  }

  private void update(UnaryOperator<AuthUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private AuthUiState current() {
    AuthUiState value = state.getValue();
    return value == null ? AuthUiState.IDLE : value;
  }

  @Nullable PrivacyNotice notice() {
    return current().notice();
  }
}
