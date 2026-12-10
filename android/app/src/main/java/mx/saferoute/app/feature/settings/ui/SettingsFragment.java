package mx.saferoute.app.feature.settings.ui;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.databinding.FragmentSettingsBinding;
import mx.saferoute.app.shared.ui.Navigator;
import org.jspecify.annotations.Nullable;

/** Ajustes del tutor (RF-006, RF-053, RF-054). */
@AndroidEntryPoint
public class SettingsFragment extends Fragment {

  private @Nullable FragmentSettingsBinding binding;
  private SettingsViewModel viewModel;
  private PreferenceAdapter adapter;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentSettingsBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentSettingsBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
    adapter = new PreferenceAdapter(viewModel::change);
    b.preferenceList.setAdapter(adapter);
    b.renameButton.setOnClickListener(v -> askName());
    b.verifyButton.setOnClickListener(v -> viewModel.resendVerification());
    b.familyButton.setOnClickListener(v -> navigate(Navigator::openFamily));
    b.switchGroupButton.setOnClickListener(v -> navigate(Navigator::switchGroup));
    b.signOutButton.setOnClickListener(v -> viewModel.signOut());
    b.deleteButton.setOnClickListener(v -> askPassword());
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    viewModel.load();
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    // El RecyclerView se registra como observador del adaptador: soltarlo evita retener la vista.
    if (binding != null) {
      binding.preferenceList.setAdapter(null);
    }
    binding = null;
  }

  private void render(SettingsUiState state) {
    FragmentSettingsBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    Profile profile = state.profile();
    if (profile != null) {
      b.profileName.setText(profile.displayName());
      b.profileEmail.setText(profile.email());
      b.verifyButton.setVisibility(profile.isEmailVerified() ? View.GONE : View.VISIBLE);
      b.emailStatus.setText(
          profile.isEmailVerified() ? R.string.settings_email_verified : R.string.settings_email_unverified);
    }
    adapter.submitList(state.globalPreferences());
    Integer message = state.error() != null ? state.error() : state.info();
    b.message.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) {
      b.message.setText(message);
    }
  }

  private void askName() {
    EditText input = new EditText(requireContext());
    input.setText(requireBinding().profileName.getText());
    new MaterialAlertDialogBuilder(requireContext())
        .setTitle(R.string.settings_rename)
        .setView(input)
        .setPositiveButton(R.string.action_save, (d, w) -> viewModel.rename(input.getText().toString()))
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  /** RF-006: confirma con la contraseña. */
  private void askPassword() {
    EditText input = new EditText(requireContext());
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    input.setHint(R.string.auth_password);
    new MaterialAlertDialogBuilder(requireContext())
        .setTitle(R.string.settings_delete_title)
        .setMessage(R.string.settings_delete_message)
        .setView(input)
        .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.deleteAccount(input.getText().toString()))
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  private void navigate(java.util.function.Consumer<Navigator> action) {
    if (requireActivity() instanceof Navigator navigator) {
      action.accept(navigator);
    }
  }

  private FragmentSettingsBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
