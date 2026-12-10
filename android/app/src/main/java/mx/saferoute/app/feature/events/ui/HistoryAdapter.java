package mx.saferoute.app.feature.events.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.ItemHistoryEventBinding;
import mx.saferoute.app.feature.dashboard.data.NamedOption;
import mx.saferoute.app.feature.events.data.EventType;
import mx.saferoute.app.feature.events.data.HistoryEvent;

/** Renglones del historial; los nombres salen de la caché y, si faltan, se usa un genérico. */
final class HistoryAdapter extends ListAdapter<HistoryEvent, HistoryAdapter.Holder> {

  private static final DateTimeFormatter WHEN =
      DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);

  private List<NamedOption> children = List.of();
  private List<NamedOption> destinations = List.of();

  HistoryAdapter() {
    super(
        new DiffUtil.ItemCallback<>() {
          @Override
          public boolean areItemsTheSame(@NonNull HistoryEvent a, @NonNull HistoryEvent b) {
            return a.safetyEventId().equals(b.safetyEventId());
          }

          @Override
          public boolean areContentsTheSame(@NonNull HistoryEvent a, @NonNull HistoryEvent b) {
            return a.equals(b);
          }
        });
  }

  void setNames(List<NamedOption> childNames, List<NamedOption> destinationNames) {
    if (!childNames.equals(children) || !destinationNames.equals(destinations)) {
      children = childNames;
      destinations = destinationNames;
      notifyItemRangeChanged(0, getItemCount());
    }
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(
        ItemHistoryEventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    HistoryEvent event = getItem(position);
    ItemHistoryEventBinding b = holder.binding;
    Context context = b.getRoot().getContext();
    String child = NamedOption.nameOf(children, event.childId());
    String destination = NamedOption.nameOf(destinations, event.destinationId());
    b.eventTitle.setText(typeText(event.type()));
    String who = child == null ? context.getString(R.string.history_unknown_child) : child;
    b.eventSubtitle.setText(
        destination == null ? who : context.getString(R.string.history_child_at, who, destination));
    b.eventTime.setText(WHEN.format(event.occurredAt().atZone(ZoneId.systemDefault())));
    b.eventUnverified.setVisibility(event.isLocationUnverified() ? View.VISIBLE : View.GONE);
  }

  @StringRes
  static int typeText(EventType type) {
    return EventTypeLabels.of(type);
  }

  static final class Holder extends RecyclerView.ViewHolder {
    final ItemHistoryEventBinding binding;

    Holder(ItemHistoryEventBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
    }
  }
}
