package mx.saferoute.app.feature.dashboard.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.color.MaterialColors;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.function.Consumer;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.ItemChildStatusBinding;
import mx.saferoute.app.feature.dashboard.data.ChildState;
import mx.saferoute.app.feature.dashboard.data.ChildStatus;

/** Tarjetas de los menores en el panel (RF-043); tocar una abre su historial. */
final class ChildStatusAdapter extends ListAdapter<ChildStatus, ChildStatusAdapter.Holder> {

  private static final DateTimeFormatter TIME = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT);

  private final Consumer<ChildStatus> onClick;

  ChildStatusAdapter(Consumer<ChildStatus> onClick) {
    super(
        new DiffUtil.ItemCallback<>() {
          @Override
          public boolean areItemsTheSame(@NonNull ChildStatus a, @NonNull ChildStatus b) {
            return a.childId().equals(b.childId());
          }

          @Override
          public boolean areContentsTheSame(@NonNull ChildStatus a, @NonNull ChildStatus b) {
            return a.equals(b);
          }
        });
    this.onClick = onClick;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(
        ItemChildStatusBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    ChildStatus child = getItem(position);
    ItemChildStatusBinding b = holder.binding;
    Context context = b.getRoot().getContext();
    b.childName.setText(child.displayName());
    b.childState.setText(stateText(child.state()));
    b.childState.setTextColor(
        MaterialColors.getColor(
            b.childState,
            child.state().isAlert()
                ? androidx.appcompat.R.attr.colorError
                : androidx.appcompat.R.attr.colorPrimary));
    if (child.nextWindowStartsAt() != null) {
      b.nextWindow.setText(
          context.getString(
              R.string.dashboard_next_window,
              TIME.format(child.nextWindowStartsAt().atZone(ZoneId.systemDefault()))));
    } else {
      b.nextWindow.setText(R.string.dashboard_no_next_window);
    }
    ChildStatus.DeviceState device = child.device();
    if (device == null) {
      b.deviceStatus.setText(R.string.device_not_linked);
    } else if (device.needsAttention()) {
      b.deviceStatus.setText(deviceProblem(device));
    } else {
      b.deviceStatus.setText(
          device.batteryLevel() == null
              ? context.getString(R.string.device_ok)
              : context.getString(R.string.device_ok_battery, device.batteryLevel()));
    }
    b.getRoot().setOnClickListener(view -> onClick.accept(child));
  }

  @StringRes
  static int stateText(ChildState state) {
    return switch (state) {
      case OFFLINE -> R.string.child_state_offline;
      case OVERDUE -> R.string.child_state_overdue;
      case AWAY -> R.string.child_state_away;
      case ON_THE_WAY -> R.string.child_state_on_the_way;
      case AT_DESTINATION -> R.string.child_state_at_destination;
      case NO_WINDOW -> R.string.child_state_no_window;
      case UNKNOWN -> R.string.child_state_unknown;
    };
  }

  @StringRes
  private static int deviceProblem(ChildStatus.DeviceState device) {
    if (!"always".equals(device.locationPermission())) {
      return R.string.device_permission_missing;
    }
    if (!device.isPreciseLocation()) {
      return R.string.device_imprecise;
    }
    if (!device.isBatteryOptimizationExempt()) {
      return R.string.device_battery_optimized;
    }
    return R.string.device_battery_low;
  }

  static final class Holder extends RecyclerView.ViewHolder {
    final ItemChildStatusBinding binding;

    Holder(ItemChildStatusBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
    }
  }
}
