package mx.saferoute.app.feature.childmode.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentChildPairingBinding;
import mx.saferoute.app.feature.auth.ui.MainViewModel;
import org.jspecify.annotations.Nullable;

/** Vinculación del teléfono del menor con el código de 6 caracteres o su QR (RF-015). */
@AndroidEntryPoint
public class ChildPairingFragment extends Fragment {

  /** Código del enlace {@code saferoute://pair?code=…}; se prellena y el menor confirma. */
  public static final String ARG_CODE = "code";

  private @Nullable FragmentChildPairingBinding binding;
  private ChildModeViewModel viewModel;
  private final ActivityResultLauncher<ScanOptions> scanner =
      registerForActivityResult(
          new ScanContract(),
          result -> {
            if (result.getContents() != null && binding != null) {
              binding.codeInput.setText(result.getContents());
              submit();
            }
          });

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentChildPairingBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentChildPairingBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(ChildModeViewModel.class);
    b.pairButton.setOnClickListener(v -> submit());
    b.scanButton.setOnClickListener(v ->
        scanner.launch(
            new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(getString(R.string.child_scan_prompt))
                .setBeepEnabled(false)
                .setOrientationLocked(false)));
    b.backButton.setOnClickListener(v ->
        new ViewModelProvider(requireActivity()).get(MainViewModel.class).cancelChildMode());
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    String code = getArguments() == null ? null : getArguments().getString(ARG_CODE);
    if (savedInstanceState == null && code != null) {
      b.codeInput.setText(code);
    }
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    binding = null;
  }

  private void submit() {
    FragmentChildPairingBinding b = requireBinding();
    Integer error = viewModel.pair(String.valueOf(b.codeInput.getText()));
    b.codeLayout.setError(error == null ? null : getString(error));
  }

  private void render(ChildModeUiState state) {
    FragmentChildPairingBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    b.pairButton.setEnabled(!state.isLoading());
    b.message.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
    if (state.error() != null) {
      b.message.setText(state.error());
    }
  }

  private FragmentChildPairingBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
