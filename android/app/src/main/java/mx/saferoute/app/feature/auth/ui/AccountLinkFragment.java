package mx.saferoute.app.feature.auth.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentAccountLinkBinding;
import mx.saferoute.app.shared.ui.Navigator;
import org.jspecify.annotations.Nullable;

/**
 * Destino de los enlaces del correo (deep links del grafo de navegación):
 * {@code saferoute://auth/verify-email?token=…} verifica al abrir (RF-003) y {@code
 * saferoute://auth/reset-password?token=…} pide la nueva contraseña (RF-004).
 */
@AndroidEntryPoint
public class AccountLinkFragment extends Fragment {

  public static final String ARG_ACTION = "action";
  public static final String ARG_TOKEN = "token";
  public static final String ACTION_VERIFY_EMAIL = "verify-email";
  public static final String ACTION_RESET_PASSWORD = "reset-password";

  private @Nullable FragmentAccountLinkBinding binding;
  private AccountLinkViewModel viewModel;

  public static Bundle args(String action, String token) {
    Bundle args = new Bundle();
    args.putString(ARG_ACTION, action);
    args.putString(ARG_TOKEN, token);
    return args;
  }

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentAccountLinkBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentAccountLinkBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(AccountLinkViewModel.class);
    Bundle args = getArguments();
    String action = args == null ? null : args.getString(ARG_ACTION);
    String token = args == null ? null : args.getString(ARG_TOKEN);
    boolean isReset = ACTION_RESET_PASSWORD.equals(action);
    b.title.setText(isReset ? R.string.link_reset_title : R.string.link_verify_title);
    b.passwordLayout.setVisibility(isReset ? View.VISIBLE : View.GONE);
    b.primaryButton.setText(isReset ? R.string.link_reset_action : R.string.action_continue);
    b.primaryButton.setOnClickListener(v -> {
      AccountLinkUiState state = viewModel.state().getValue();
      if (state != null && state.isDone() || token == null || !isReset) {
        close();
      } else {
        viewModel.resetPassword(token, text());
      }
    });
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    if (token == null || token.isBlank()) {
      b.message.setVisibility(View.VISIBLE);
      b.message.setText(R.string.error_link_invalid);
    } else if (!isReset) {
      viewModel.verifyEmail(token);
    }
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    binding = null;
  }

  private void render(AccountLinkUiState state) {
    FragmentAccountLinkBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    b.primaryButton.setEnabled(!state.isLoading());
    b.passwordLayout.setError(state.passwordError() == null ? null : getString(state.passwordError()));
    if (state.isDone()) {
      b.passwordLayout.setVisibility(View.GONE);
      b.primaryButton.setText(R.string.action_continue);
    }
    b.message.setVisibility(state.message() == null ? View.GONE : View.VISIBLE);
    if (state.message() != null) {
      b.message.setText(state.message());
    }
  }

  private void close() {
    if (requireActivity() instanceof Navigator navigator) {
      navigator.back();
    }
  }

  private String text() {
    FragmentAccountLinkBinding b = requireBinding();
    return b.passwordLayout.getEditText() == null || b.passwordLayout.getEditText().getText() == null
        ? ""
        : b.passwordLayout.getEditText().getText().toString();
  }

  private FragmentAccountLinkBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
