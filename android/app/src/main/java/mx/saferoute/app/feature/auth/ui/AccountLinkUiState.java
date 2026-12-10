package mx.saferoute.app.feature.auth.ui;

import org.jspecify.annotations.Nullable;

/**
 * Enlace del correo: verificación (RF-003) o restablecimiento de contraseña (RF-004). {@code
 * isDone} indica que el enlace ya se aplicó y solo queda continuar.
 */
public record AccountLinkUiState(
    boolean isLoading, boolean isDone, @Nullable Integer message, @Nullable Integer passwordError) {

  public static final AccountLinkUiState IDLE = new AccountLinkUiState(false, false, null, null);

  public AccountLinkUiState loading() {
    return new AccountLinkUiState(true, false, null, null);
  }

  public AccountLinkUiState done(int successMessage) {
    return new AccountLinkUiState(false, true, successMessage, null);
  }

  public AccountLinkUiState failed(int error) {
    return new AccountLinkUiState(false, false, error, null);
  }

  public AccountLinkUiState invalidPassword(int error) {
    return new AccountLinkUiState(false, false, null, error);
  }
}
