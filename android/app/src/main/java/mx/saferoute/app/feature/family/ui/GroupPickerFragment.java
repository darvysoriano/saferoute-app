package mx.saferoute.app.feature.family.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentListBinding;
import mx.saferoute.app.feature.auth.ui.MainUiState;
import mx.saferoute.app.feature.auth.ui.MainViewModel;
import mx.saferoute.app.feature.family.data.FamilyGroup;
import mx.saferoute.app.shared.ui.RowAdapter;
import org.jspecify.annotations.Nullable;

/** Selector del grupo familiar activo (RF-013). */
@AndroidEntryPoint
public class GroupPickerFragment extends Fragment {

  private @Nullable FragmentListBinding binding;
  private MainViewModel viewModel;
  private RowAdapter<FamilyGroup> adapter;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentListBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentListBinding b = requireBinding();
    viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
    adapter =
        new RowAdapter<>(
            group ->
                new RowAdapter.Row(
                    group.familyGroupId(),
                    group.name(),
                    getResources()
                        .getQuantityString(R.plurals.family_members, group.memberCount(), group.memberCount())
                        + (group.isOwner() ? " · " + getString(R.string.family_role_owner) : ""),
                    null,
                    null),
            group -> viewModel.selectGroup(group.familyGroupId()),
            group -> {},
            group -> {});
    b.list.setAdapter(adapter);
    b.title.setText(R.string.family_pick_group);
    b.addButton.setVisibility(View.GONE);
    b.secondaryButton.setText(R.string.action_retry);
    b.secondaryButton.setOnClickListener(v -> viewModel.refresh());
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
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

  private void render(MainUiState state) {
    FragmentListBinding b = requireBinding();
    adapter.submitList(state.groups());
    b.progress.setVisibility(state.isBusy() ? View.VISIBLE : View.GONE);
    b.message.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
    b.secondaryButton.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
    if (state.error() != null) {
      b.message.setText(state.error());
    }
  }

  private FragmentListBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
