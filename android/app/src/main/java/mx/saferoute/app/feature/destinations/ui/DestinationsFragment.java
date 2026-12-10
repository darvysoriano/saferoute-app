package mx.saferoute.app.feature.destinations.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentListBinding;
import mx.saferoute.app.feature.destinations.data.Destination;
import mx.saferoute.app.shared.ui.Navigator;
import mx.saferoute.app.shared.ui.RowAdapter;
import org.jspecify.annotations.Nullable;

/** Destinos del grupo con pausa, reanudación, edición y eliminación (RF-025, RF-027). */
@AndroidEntryPoint
public class DestinationsFragment extends Fragment {

  private @Nullable FragmentListBinding binding;
  private DestinationsViewModel viewModel;
  private RowAdapter<Destination> adapter;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentListBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentListBinding b = requireBinding();
    viewModel = new ViewModelProvider(requireActivity()).get(DestinationsViewModel.class);
    adapter =
        new RowAdapter<>(
            destination ->
                new RowAdapter.Row(
                    destination.destinationId(),
                    destination.name(),
                    subtitle(destination),
                    getString(destination.isPaused() ? R.string.destinations_resume : R.string.destinations_pause),
                    getString(R.string.action_delete)),
            destination -> open(destination.destinationId()),
            destination -> viewModel.setPaused(destination, !destination.isPaused()),
            this::confirmDelete);
    b.list.setAdapter(adapter);
    b.title.setText(R.string.destinations_title);
    b.addButton.setText(R.string.destinations_add);
    b.addButton.setOnClickListener(v -> open(null));
    b.secondaryButton.setVisibility(View.GONE);
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    viewModel.load();
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    // El RecyclerView se registra como observador del adaptador: soltarlo evita retener la vista.
    if (binding != null) {
      binding.list.setAdapter(null);
    }
    binding = null;
  }

  private String subtitle(Destination destination) {
    DestinationsUiState state = viewModel.state().getValue();
    List<String> parts = new ArrayList<>();
    parts.add(ScheduleFormatter.summary(destination.schedule(), Locale.getDefault()));
    if (state != null && !state.childNames(destination).isEmpty()) {
      parts.add(state.childNames(destination));
    }
    if (destination.isPaused()) {
      parts.add(getString(R.string.destinations_paused));
    }
    if (destination.isPendingSync()) {
      parts.add(getString(R.string.destinations_pending_sync));
    }
    return String.join(" · ", parts);
  }

  private void open(@Nullable String destinationId) {
    if (requireActivity() instanceof Navigator navigator) {
      navigator.openDestinationEditor(destinationId);
    }
  }

  private void confirmDelete(Destination destination) {
    new MaterialAlertDialogBuilder(requireContext())
        .setTitle(getString(R.string.destinations_delete_title, destination.name()))
        .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.delete(destination))
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  private void render(DestinationsUiState state) {
    FragmentListBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    adapter.submitList(state.destinations());
    boolean isEmpty = !state.isLoading() && state.destinations().isEmpty() && state.error() == null;
    Integer message = state.error() != null ? state.error() : isEmpty ? Integer.valueOf(R.string.destinations_empty) : null;
    b.message.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) {
      b.message.setText(message);
    }
  }

  private FragmentListBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
