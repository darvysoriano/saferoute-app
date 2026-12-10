package mx.saferoute.app.feature.children.ui;

import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.DialogChildBinding;
import mx.saferoute.app.databinding.DialogPairingBinding;
import mx.saferoute.app.databinding.FragmentListBinding;
import mx.saferoute.app.feature.children.data.Child;
import mx.saferoute.app.feature.children.data.PairingCode;
import mx.saferoute.app.shared.ui.RowAdapter;
import org.jspecify.annotations.Nullable;

/** Menores del grupo con alta, edición, baja y vinculación por código o QR (RF-014 a RF-019). */
@AndroidEntryPoint
public class ChildrenFragment extends Fragment {

  private static final DateTimeFormatter TIME = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT);

  private @Nullable FragmentListBinding binding;
  private ChildrenViewModel viewModel;
  private RowAdapter<Child> adapter;
  private @Nullable AlertDialog pairingDialog;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentListBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentListBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(ChildrenViewModel.class);
    adapter =
        new RowAdapter<>(
            child ->
                new RowAdapter.Row(
                    child.childId(),
                    child.displayName(),
                    subtitle(child),
                    getString(R.string.children_pair),
                    child.isPaired() ? getString(R.string.children_unpair) : null),
            this::showEditor,
            viewModel::requestPairingCode,
            child -> viewModel.unpair(child.childId()));
    b.list.setAdapter(adapter);
    b.title.setText(R.string.children_title);
    b.addButton.setText(R.string.children_add);
    b.addButton.setOnClickListener(v -> showEditor(null));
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
    if (pairingDialog != null) {
      pairingDialog.dismiss();
    }
    binding = null;
  }

  private String subtitle(Child child) {
    String paired = getString(child.isPaired() ? R.string.children_paired : R.string.children_not_paired);
    return child.birthYear() == null
        ? paired
        : getString(R.string.children_born, child.birthYear()) + " · " + paired;
  }

  private void render(ChildrenUiState state) {
    FragmentListBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    adapter.submitList(state.children());
    boolean isEmpty = !state.isLoading() && state.children().isEmpty() && state.error() == null;
    Integer message = state.error() != null ? state.error() : isEmpty ? Integer.valueOf(R.string.children_empty) : null;
    b.message.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) {
      b.message.setText(message);
    }
    if (state.pairing() != null && pairingDialog == null) {
      showPairing(state.pairing(), state.pairingChildName());
    }
  }

  /** Alta o edición (con borrar) del menor. */
  private void showEditor(@Nullable Child child) {
    DialogChildBinding form = DialogChildBinding.inflate(getLayoutInflater());
    if (child != null) {
      form.nameInput.setText(child.displayName());
      form.yearInput.setText(child.birthYear() == null ? "" : String.valueOf(child.birthYear()));
    }
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(child == null ? R.string.children_add : R.string.children_edit)
            .setView(form.getRoot())
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null);
    if (child != null) {
      builder.setNeutralButton(R.string.action_delete, (d, w) -> confirmDelete(child));
    }
    AlertDialog dialog = builder.show();
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
      Integer error =
          viewModel.save(
              child == null ? null : child.childId(),
              String.valueOf(form.nameInput.getText()),
              String.valueOf(form.yearInput.getText()));
      if (error == null) {
        dialog.dismiss();
      } else {
        form.nameLayout.setError(getString(error));
      }
    });
  }

  private void confirmDelete(Child child) {
    new MaterialAlertDialogBuilder(requireContext())
        .setTitle(getString(R.string.children_delete_title, child.displayName()))
        .setMessage(R.string.children_delete_message)
        .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.delete(child.childId()))
        .setNegativeButton(R.string.action_cancel, null)
        .show();
  }

  /** RF-015: código de texto y QR; vence a los 15 minutos. */
  private void showPairing(PairingCode code, @Nullable String childName) {
    DialogPairingBinding view = DialogPairingBinding.inflate(getLayoutInflater());
    view.pairingCode.setText(code.code());
    view.pairingExpires.setText(
        getString(R.string.children_pairing_expires, TIME.format(code.expiresAt().atZone(ZoneId.systemDefault()))));
    byte[] png = code.qrPng();
    if (png != null) {
      view.pairingQr.setImageBitmap(BitmapFactory.decodeByteArray(png, 0, png.length));
    } else {
      view.pairingQr.setVisibility(View.GONE);
    }
    pairingDialog =
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.children_pairing_title, childName == null ? "" : childName))
            .setView(view.getRoot())
            .setPositiveButton(R.string.action_close, null)
            .setOnDismissListener(d -> {
              pairingDialog = null;
              viewModel.dismissPairing();
            })
            .show();
  }

  private FragmentListBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
