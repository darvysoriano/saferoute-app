package mx.saferoute.app.feature.auth.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.textfield.TextInputLayout;
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentAuthBinding;
import org.jspecify.annotations.Nullable;

/**
 * Inicio de sesión y registro en una pantalla con dos modos, más Google (RF-001, RF-002, RF-004,
 * RF-005, RF-060).
 */
@AndroidEntryPoint
public class AuthFragment extends Fragment {

  static final String STATE_REGISTER = "register";

  @javax.inject.Inject mx.saferoute.app.feature.auth.data.GoogleIdTokenSource google;

  private @Nullable FragmentAuthBinding binding;
  private AuthViewModel viewModel;
  private boolean isRegister;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentAuthBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentAuthBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
    isRegister = savedInstanceState != null && savedInstanceState.getBoolean(STATE_REGISTER);
    b.primaryButton.setOnClickListener(v -> submit());
    b.switchModeButton.setOnClickListener(v -> setRegister(!isRegister));
    b.forgotButton.setOnClickListener(v -> viewModel.forgotPassword(text(b.emailLayout)));
    b.noticeLink.setOnClickListener(v -> openNotice());
    b.googleButton.setVisibility(google.isAvailable() ? View.VISIBLE : View.GONE);
    b.googleButton.setOnClickListener(v -> signInWithGoogle());
    b.childModeButton.setOnClickListener(v ->
        new ViewModelProvider(requireActivity()).get(MainViewModel.class).startChildMode());
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    setRegister(isRegister);
  }

  @Override
  public void onSaveInstanceState(@NonNull Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putBoolean(STATE_REGISTER, isRegister);
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    binding = null;
  }

  private void setRegister(boolean register) {
    isRegister = register;
    FragmentAuthBinding b = requireBinding();
    int registerOnly = register ? View.VISIBLE : View.GONE;
    b.nameLayout.setVisibility(registerOnly);
    b.noticeCheck.setVisibility(registerOnly);
    b.noticeLink.setVisibility(registerOnly);
    b.forgotButton.setVisibility(register ? View.GONE : View.VISIBLE);
    b.title.setText(register ? R.string.auth_register_title : R.string.auth_login_title);
    b.primaryButton.setText(register ? R.string.auth_register : R.string.auth_login);
    b.switchModeButton.setText(register ? R.string.auth_have_account : R.string.auth_no_account);
    if (register) {
      viewModel.loadNotice();
    }
  }

  private void submit() {
    FragmentAuthBinding b = requireBinding();
    if (isRegister) {
      viewModel.register(
          text(b.nameLayout), text(b.emailLayout), text(b.passwordLayout), b.noticeCheck.isChecked());
    } else {
      viewModel.login(text(b.emailLayout), text(b.passwordLayout));
    }
  }

  private void signInWithGoogle() {
    google.request(
        requireActivity(),
        new mx.saferoute.app.feature.auth.data.GoogleIdTokenSource.Callback() {
          @Override
          public void onToken(String idToken) {
            viewModel.signInWithGoogle(idToken, isRegister && requireBinding().noticeCheck.isChecked());
          }

          @Override
          public void onError(boolean isCancelled) {
            viewModel.googleFailed(isCancelled);
          }
        });
  }

  private void openNotice() {
    AuthUiState state = viewModel.state().getValue();
    if (state != null && state.notice() != null) {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(state.notice().url())));
    }
  }

  private void render(AuthUiState state) {
    FragmentAuthBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    b.primaryButton.setEnabled(!state.isLoading());
    b.googleButton.setEnabled(!state.isLoading());
    if (Integer.valueOf(R.string.auth_google_needs_notice).equals(state.error()) && !isRegister) {
      setRegister(true);
    }
    setError(b.nameLayout, state.nameError());
    setError(b.emailLayout, state.emailError());
    setError(b.passwordLayout, state.passwordError());
    b.noticeCheck.setError(state.consentError() == null ? null : getString(state.consentError()));
    Integer message = state.error() != null ? state.error() : state.info();
    b.message.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) {
      b.message.setText(message);
    }
    if (state.notice() != null) {
      b.noticeCheck.setText(getString(R.string.auth_accept_notice, state.notice().version()));
    }
  }

  private void setError(TextInputLayout layout, @Nullable Integer error) {
    layout.setError(error == null ? null : getString(error));
  }

  private static String text(TextInputLayout layout) {
    return layout.getEditText() == null || layout.getEditText().getText() == null
        ? ""
        : layout.getEditText().getText().toString();
  }

  private FragmentAuthBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
