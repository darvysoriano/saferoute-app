package mx.saferoute.app.feature.childmode.ui;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Map;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentChildHomeBinding;
import mx.saferoute.app.feature.childmode.data.ChildStatusNotifier;
import mx.saferoute.app.feature.childmode.data.PermissionGuide;
import mx.saferoute.app.feature.childmode.data.PermissionSnapshot;
import org.jspecify.annotations.Nullable;

/**
 * Pantalla del modo menor. Arriba, siempre visible, el aviso de que la ubicación se usa para
 * avisar de llegadas y salidas (RF-018), que además queda como notificación fija. Debajo, el
 * asistente de permisos en el orden que exige Android (RF-017): ubicación precisa, «Permitir
 * siempre», notificaciones y exclusión de la optimización de batería.
 */
@AndroidEntryPoint
public class ChildHomeFragment extends Fragment {

  private static final DateTimeFormatter TIME = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT);

  private @Nullable FragmentChildHomeBinding binding;
  private ChildModeViewModel viewModel;

  private final ActivityResultLauncher<String[]> foregroundLocation =
      registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), granted -> afterGrant());
  private final ActivityResultLauncher<String> singlePermission =
      registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> afterGrant());

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentChildHomeBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentChildHomeBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(ChildModeViewModel.class);
    b.stepLocationButton.setOnClickListener(v -> request(PermissionGuide.Step.PRECISE_LOCATION));
    b.stepBackgroundButton.setOnClickListener(v -> request(PermissionGuide.Step.BACKGROUND_LOCATION));
    b.stepNotificationsButton.setOnClickListener(v -> request(PermissionGuide.Step.NOTIFICATIONS));
    b.stepBatteryButton.setOnClickListener(v -> request(PermissionGuide.Step.BATTERY_OPTIMIZATION));
    b.sendStatusButton.setOnClickListener(v -> viewModel.sendStatusNow());
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
  }

  @Override
  public void onResume() {
    super.onResume();
    viewModel.start();
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    binding = null;
  }

  private void afterGrant() {
    viewModel.refresh();
    viewModel.sendStatusNow();
  }

  /** Pide el permiso del paso o abre el ajuste del sistema que corresponde. */
  void request(PermissionGuide.Step step) {
    switch (step) {
      case PRECISE_LOCATION ->
          foregroundLocation.launch(
              new String[] {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
      case BACKGROUND_LOCATION -> singlePermission.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
      case NOTIFICATIONS -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          singlePermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
          startActivity(
              new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                  .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName()));
        }
      }
      case BATTERY_OPTIMIZATION ->
          startActivity(
              new Intent(
                  Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                  Uri.parse("package:" + requireContext().getPackageName())));
    }
  }

  private void render(ChildModeUiState state) {
    FragmentChildHomeBinding b = requireBinding();
    String childName = state.session() == null ? "" : state.session().childName();
    b.noticeText.setText(getString(R.string.child_notice_text, childName));
    if (state.session() != null) {
      ChildStatusNotifier.show(requireContext(), childName);
    }
    PermissionSnapshot snapshot = state.permissions();
    if (snapshot != null) {
      Map<PermissionGuide.Step, StepViews> views =
          Map.of(
              PermissionGuide.Step.PRECISE_LOCATION, new StepViews(b.stepLocationStatus, b.stepLocationButton),
              PermissionGuide.Step.BACKGROUND_LOCATION, new StepViews(b.stepBackgroundStatus, b.stepBackgroundButton),
              PermissionGuide.Step.NOTIFICATIONS, new StepViews(b.stepNotificationsStatus, b.stepNotificationsButton),
              PermissionGuide.Step.BATTERY_OPTIMIZATION, new StepViews(b.stepBatteryStatus, b.stepBatteryButton));
      PermissionGuide.Step next = PermissionGuide.next(snapshot);
      for (PermissionGuide.StepState step : PermissionGuide.steps(snapshot)) {
        StepViews pair = views.get(step.step());
        pair.status().setText(step.isGranted() ? R.string.child_step_done : R.string.child_step_pending);
        pair.button().setVisibility(step.isGranted() ? View.GONE : View.VISIBLE);
        pair.button().setEnabled(step.step() == next);
      }
      b.progressText.setText(getString(R.string.child_progress, PermissionGuide.grantedCount(snapshot)));
      b.guideHint.setText(PermissionGuide.isComplete(snapshot) ? R.string.child_guide_complete : hint(next));
    }
    b.lastHeartbeat.setText(
        state.lastHeartbeat() == null
            ? getString(R.string.child_never_sent)
            : getString(R.string.child_last_sent, TIME.format(state.lastHeartbeat().atZone(ZoneId.systemDefault()))));
    Integer message = state.error() != null ? state.error() : state.info();
    b.message.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) {
      b.message.setText(message);
    }
  }

  @StringRes
  static int hint(PermissionGuide.@Nullable Step step) {
    if (step == null) {
      return R.string.child_guide_complete;
    }
    return switch (step) {
      case PRECISE_LOCATION -> R.string.child_hint_location;
      case BACKGROUND_LOCATION -> R.string.child_hint_background;
      case NOTIFICATIONS -> R.string.child_hint_notifications;
      case BATTERY_OPTIMIZATION -> R.string.child_hint_battery;
    };
  }

  private record StepViews(TextView status, MaterialButton button) {}

  private FragmentChildHomeBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
