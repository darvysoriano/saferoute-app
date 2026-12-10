package mx.saferoute.app.feature.family.ui;

import android.content.Intent;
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
import mx.saferoute.app.feature.family.data.GroupDetail;
import mx.saferoute.app.shared.ui.Navigator;
import mx.saferoute.app.shared.ui.RowAdapter;
import org.jspecify.annotations.Nullable;

/**
 * Tutores del grupo, nombre del grupo (RF-010, solo el tutor principal), invitación por enlace
 * (RF-011) y revocación (RF-012).
 */
@AndroidEntryPoint
public class FamilyFragment extends Fragment {

  private @Nullable FragmentListBinding binding;
  private FamilyViewModel viewModel;
  private RowAdapter<GroupDetail.Member> adapter;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentListBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentListBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(FamilyViewModel.class);
    adapter =
        new RowAdapter<>(
            member -> {
              FamilyUiState state = viewModel.state().getValue();
              boolean canRevoke =
                  state != null && state.isOwner() && !"owner".equals(member.role());
              return new RowAdapter.Row(
                  member.guardianId(),
                  member.displayName(),
                  getString("owner".equals(member.role()) ? R.string.family_role_owner : R.string.family_role_member),
                  null,
                  canRevoke ? getString(R.string.family_revoke) : null);
            },
            member -> {},
            member -> {},
            member -> viewModel.revoke(member.guardianId()));
    b.list.setAdapter(adapter);
    b.title.setText(R.string.family_title);
    b.title.setOnClickListener(v -> askGroupName());
    b.addButton.setText(R.string.family_invite);
    b.addButton.setOnClickListener(v -> viewModel.invite());
    b.secondaryButton.setText(R.string.family_switch_group);
    b.secondaryButton.setOnClickListener(v -> {
      if (requireActivity() instanceof Navigator navigator) {
        navigator.switchGroup();
      }
    });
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

  private void render(FamilyUiState state) {
    FragmentListBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    adapter.submitList(state.group() == null ? java.util.List.of() : state.group().members());
    b.message.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
    if (state.error() != null) {
      b.message.setText(state.error());
    }
    if (state.group() != null) {
      b.title.setText(
          state.group().name().isEmpty()
              ? getString(R.string.family_title)
              : getString(R.string.family_title_named, state.group().name()));
      b.title.setContentDescription(
          state.isOwner() ? getString(R.string.family_rename_hint, b.title.getText()) : null);
    }
    if (state.inviteUrl() != null) {
      Intent share =
          new Intent(Intent.ACTION_SEND)
              .setType("text/plain")
              .putExtra(Intent.EXTRA_TEXT, getString(R.string.family_invite_text, state.inviteUrl()));
      viewModel.inviteShown();
      startActivity(Intent.createChooser(share, getString(R.string.family_invite)));
    }
  }

  /** RF-010: el tutor principal toca el título para cambiar el nombre del grupo. */
  private void askGroupName() {
    FamilyUiState state = viewModel.state().getValue();
    if (state == null || !state.isOwner() || state.group() == null) {
      return;
    }
    android.widget.EditText input = new android.widget.EditText(requireContext());
    input.setText(state.group().name());
    new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
        .setTitle(R.string.family_rename)
        .setView(input)
        .setPositiveButton(R.string.action_save, (d, w) -> viewModel.rename(input.getText().toString()))
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  private FragmentListBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
