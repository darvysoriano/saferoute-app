package mx.saferoute.app.feature.settings.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.util.function.Consumer;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.Preference;
import mx.saferoute.app.databinding.ItemPreferenceBinding;

/** Un renglón por tipo de aviso con «activo» y «prioritario» (RF-053, RF-054). */
final class PreferenceAdapter extends ListAdapter<Preference, PreferenceAdapter.Holder> {

  private final Consumer<Preference> onChange;

  PreferenceAdapter(Consumer<Preference> onChange) {
    super(
        new DiffUtil.ItemCallback<>() {
          @Override
          public boolean areItemsTheSame(@NonNull Preference a, @NonNull Preference b) {
            return a.eventType().equals(b.eventType());
          }

          @Override
          public boolean areContentsTheSame(@NonNull Preference a, @NonNull Preference b) {
            return a.equals(b);
          }
        });
    this.onChange = onChange;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(ItemPreferenceBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    Preference preference = getItem(position);
    ItemPreferenceBinding b = holder.binding;
    b.preferenceLabel.setText(label(preference.eventType()));
    b.enabledSwitch.setOnCheckedChangeListener(null);
    b.prioritySwitch.setOnCheckedChangeListener(null);
    b.enabledSwitch.setChecked(preference.isEnabled());
    b.prioritySwitch.setChecked(preference.isPriority());
    b.prioritySwitch.setEnabled(preference.isEnabled());
    b.enabledSwitch.setOnCheckedChangeListener((v, checked) -> onChange.accept(preference.withEnabled(checked)));
    b.prioritySwitch.setOnCheckedChangeListener((v, checked) -> onChange.accept(preference.withPriority(checked)));
  }

  @StringRes
  static int label(String eventType) {
    return switch (eventType) {
      case "ARRIVAL" -> R.string.event_arrival;
      case "LATE_ARRIVAL" -> R.string.event_late_arrival;
      case "DEPARTURE" -> R.string.event_departure;
      case "RETURN" -> R.string.event_return;
      case "NO_ARRIVAL" -> R.string.event_no_arrival;
      case "PERMISSION_REVOKED" -> R.string.event_permission_revoked;
      case "DEVICE_OFFLINE" -> R.string.event_device_offline;
      case "DEVICE_RECONNECTED" -> R.string.event_device_reconnected;
      case "BATTERY_LOW" -> R.string.event_battery_low;
      default -> R.string.event_unknown;
    };
  }

  static final class Holder extends RecyclerView.ViewHolder {
    final ItemPreferenceBinding binding;

    Holder(ItemPreferenceBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
    }
  }
}
