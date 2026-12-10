package mx.saferoute.app.feature.inbox.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.function.Consumer;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.ItemInboxEntryBinding;
import mx.saferoute.app.feature.events.ui.EventTypeLabels;
import mx.saferoute.app.feature.inbox.data.InboxEntry;

/** Renglones de Eventos: los no leídos en negritas con su indicador; los prioritarios marcados. */
final class InboxAdapter extends ListAdapter<InboxEntry, InboxAdapter.Holder> {

  private static final DateTimeFormatter WHEN =
      DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);

  private final Consumer<InboxEntry> onOpen;

  InboxAdapter(Consumer<InboxEntry> onOpen) {
    super(
        new DiffUtil.ItemCallback<>() {
          @Override
          public boolean areItemsTheSame(@NonNull InboxEntry a, @NonNull InboxEntry b) {
            return a.notificationId().equals(b.notificationId());
          }

          @Override
          public boolean areContentsTheSame(@NonNull InboxEntry a, @NonNull InboxEntry b) {
            return a.equals(b);
          }
        });
    this.onOpen = onOpen;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(
        ItemInboxEntryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    InboxEntry entry = getItem(position);
    ItemInboxEntryBinding b = holder.binding;
    Context context = b.getRoot().getContext();
    b.entryTitle.setText(EventTypeLabels.of(entry.type()));
    b.entryTitle.setTypeface(null, entry.isRead() ? Typeface.NORMAL : Typeface.BOLD);
    String who =
        entry.childName() == null ? context.getString(R.string.history_unknown_child) : entry.childName();
    b.entrySubtitle.setText(
        entry.destinationName() == null
            ? who
            : context.getString(R.string.history_child_at, who, entry.destinationName()));
    b.entryTime.setText(WHEN.format(entry.occurredAt().atZone(ZoneId.systemDefault())));
    b.entryUnread.setVisibility(entry.isRead() ? View.INVISIBLE : View.VISIBLE);
    b.entryPriority.setVisibility(entry.isHighPriority() ? View.VISIBLE : View.GONE);
    b.entryUnverified.setVisibility(entry.isLocationUnverified() ? View.VISIBLE : View.GONE);
    b.getRoot().setContentDescription(
        context.getString(
            entry.isRead() ? R.string.inbox_entry_read : R.string.inbox_entry_unread,
            b.entryTitle.getText(),
            b.entrySubtitle.getText(),
            b.entryTime.getText()));
    b.getRoot().setOnClickListener(v -> onOpen.accept(entry));
  }

  static final class Holder extends RecyclerView.ViewHolder {
    final ItemInboxEntryBinding binding;

    Holder(ItemInboxEntryBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
    }
  }
}
