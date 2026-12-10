package mx.saferoute.app.shared.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.util.function.Consumer;
import java.util.function.Function;
import mx.saferoute.app.databinding.ItemRowBinding;
import org.jspecify.annotations.Nullable;

/**
 * Lista genérica de renglones con título, subtítulo y hasta dos acciones; la usan menores,
 * destinos, grupos y tutores.
 */
public final class RowAdapter<T> extends ListAdapter<T, RowAdapter.Holder> {

  /** Contenido de un renglón; una acción nula no se muestra. */
  public record Row(
      String id, String title, String subtitle, @Nullable String primaryAction, @Nullable String secondaryAction) {}

  private final Function<T, Row> binder;
  private final Consumer<T> onClick;
  private final Consumer<T> onPrimary;
  private final Consumer<T> onSecondary;

  public RowAdapter(
      Function<T, Row> binder, Consumer<T> onClick, Consumer<T> onPrimary, Consumer<T> onSecondary) {
    super(
        new DiffUtil.ItemCallback<>() {
          @Override
          public boolean areItemsTheSame(@NonNull T a, @NonNull T b) {
            return binder.apply(a).id().equals(binder.apply(b).id());
          }

          @Override
          public boolean areContentsTheSame(@NonNull T a, @NonNull T b) {
            return binder.apply(a).equals(binder.apply(b));
          }
        });
    this.binder = binder;
    this.onClick = onClick;
    this.onPrimary = onPrimary;
    this.onSecondary = onSecondary;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(ItemRowBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    T item = getItem(position);
    Row row = binder.apply(item);
    ItemRowBinding b = holder.binding;
    b.rowTitle.setText(row.title());
    b.rowSubtitle.setText(row.subtitle());
    b.rowSubtitle.setVisibility(row.subtitle().isEmpty() ? View.GONE : View.VISIBLE);
    bind(b.rowPrimary, row.primaryAction(), () -> onPrimary.accept(item));
    bind(b.rowSecondary, row.secondaryAction(), () -> onSecondary.accept(item));
    b.getRoot().setOnClickListener(v -> onClick.accept(item));
  }

  private static void bind(android.widget.Button button, @Nullable String text, Runnable action) {
    button.setVisibility(text == null ? View.GONE : View.VISIBLE);
    if (text != null) {
      button.setText(text);
      button.setOnClickListener(v -> action.run());
    }
  }

  public static final class Holder extends RecyclerView.ViewHolder {
    final ItemRowBinding binding;

    Holder(ItemRowBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
    }
  }
}
