package mx.saferoute.app.feature.auth.ui;

import mx.saferoute.app.core.account.PrivacyNotice;
import org.jspecify.annotations.Nullable;

/**
 * Estado de inicio de sesión y registro. Los errores de campo son recursos de texto; {@code info}
 * es un aviso de éxito (p. ej. enlace de recuperación enviado).
 */
public record AuthUiState(
    boolean isLoading,
    @Nullable PrivacyNotice notice,
    @Nullable Integer error,
    @Nullable Integer info,
    @Nullable Integer nameError,
    @Nullable Integer emailError,
    @Nullable Integer passwordError,
    @Nullable Integer consentError) {

  public static final AuthUiState IDLE =
      new AuthUiState(false, null, null, null, null, null, null, null);

  public AuthUiState loading() {
    return new AuthUiState(true, notice, null, null, null, null, null, null);
  }

  public AuthUiState withNotice(@Nullable PrivacyNotice value) {
    return new AuthUiState(isLoading, value, error, info, nameError, emailError, passwordError, consentError);
  }

  public AuthUiState done(@Nullable Integer newError, @Nullable Integer newInfo) {
    return new AuthUiState(false, notice, newError, newInfo, null, null, null, null);
  }

  public AuthUiState invalid(
      @Nullable Integer name, @Nullable Integer email, @Nullable Integer password, @Nullable Integer consent) {
    return new AuthUiState(false, notice, null, null, name, email, password, consent);
  }
}
