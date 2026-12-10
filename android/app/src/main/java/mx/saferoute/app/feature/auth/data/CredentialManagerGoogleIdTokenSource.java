package mx.saferoute.app.feature.auth.data;

import android.app.Activity;
import android.os.CancellationSignal;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

/**
 * ID token de Google con Credential Manager (SDD §5.4, ADR de autenticación). El client ID de
 * servidor sale de {@code BuildConfig.GOOGLE_SERVER_CLIENT_ID}; vacío deshabilita el botón.
 */
public final class CredentialManagerGoogleIdTokenSource implements GoogleIdTokenSource {

  private final String serverClientId;

  public CredentialManagerGoogleIdTokenSource(String serverClientId) {
    this.serverClientId = serverClientId;
  }

  @Override
  public boolean isAvailable() {
    return !serverClientId.isBlank() && !serverClientId.startsWith("<");
  }

  @Override
  public void request(Activity activity, Callback callback) {
    GetGoogleIdOption option =
        new GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(serverClientId)
            .build();
    GetCredentialRequest request = new GetCredentialRequest.Builder().addCredentialOption(option).build();
    CredentialManager.create(activity)
        .getCredentialAsync(
            activity,
            request,
            new CancellationSignal(),
            ContextCompat.getMainExecutor(activity),
            new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
              @Override
              public void onResult(GetCredentialResponse response) {
                Credential credential = response.getCredential();
                if (credential instanceof CustomCredential custom
                    && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(custom.getType())) {
                  callback.onToken(GoogleIdTokenCredential.createFrom(custom.getData()).getIdToken());
                } else {
                  callback.onError(false);
                }
              }

              @Override
              public void onError(GetCredentialException e) {
                // No se registra el detalle: puede traer el correo de la cuenta (RNF-SEG-08).
                callback.onError(e instanceof GetCredentialCancellationException);
              }
            });
  }
}
