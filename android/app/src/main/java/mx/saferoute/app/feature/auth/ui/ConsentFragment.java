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
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.databinding.FragmentConsentBinding;
import org.jspecify.annotations.Nullable;

/**
 * Aceptación de la versión vigente del aviso, incluido el tratamiento de la ubicación del menor
 * (RF-060, RF-061, RNF-PRI-02). Bloquea el resto de la app hasta aceptar.
 */
@AndroidEntryPoint
public class ConsentFragment extends Fragment {

  static final String NOTICE_URL_FALLBACK = "https://saferoute.example/privacidad";

  private @Nullable FragmentConsentBinding binding;
  private MainViewModel viewModel;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentConsentBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentConsentBinding b = requireBinding();
    viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
    b.acceptButton.setOnClickListener(v -> viewModel.acceptConsents());
    b.signOutButton.setOnClickListener(v -> viewModel.signOut());
    b.noticeLink.setOnClickListener(v ->
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(NOTICE_URL_FALLBACK))));
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    binding = null;
  }

  private void render(MainUiState state) {
    FragmentConsentBinding b = requireBinding();
    Profile profile = state.profile();
    b.version.setText(
        getString(
            R.string.consent_version,
            profile == null || profile.noticeVersion() == null ? "—" : profile.noticeVersion()));
    b.acceptButton.setEnabled(!state.isBusy());
    b.message.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
    if (state.error() != null) {
      b.message.setText(state.error());
    }
  }

  private FragmentConsentBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
