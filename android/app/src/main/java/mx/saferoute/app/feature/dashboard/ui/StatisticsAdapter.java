package mx.saferoute.app.feature.dashboard.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.ItemStatisticsBucketBinding;
import mx.saferoute.app.feature.dashboard.data.EventCounts;
import mx.saferoute.app.feature.dashboard.data.Statistics;
import org.jspecify.annotations.Nullable;

/** Un renglón por periodo, del más reciente al más antiguo, con una barra proporcional (RF-055). */
final class StatisticsAdapter extends RecyclerView.Adapter<StatisticsAdapter.Holder> {

  private @Nullable Statistics statistics;
  private List<Statistics.Bucket> rows = List.of();

  void submit(@Nullable Statistics value) {
    statistics = value;
    List<Statistics.Bucket> newest = new ArrayList<>(value == null ? List.of() : value.buckets());
    Collections.reverse(newest); // List.reversed() no existe antes de Android 15.
    rows = newest;
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(
        ItemStatisticsBucketBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    Statistics value = statistics;
    if (value == null) {
      return;
    }
    Statistics.Bucket bucket = rows.get(position);
    ItemStatisticsBucketBinding b = holder.binding;
    Locale locale = b.getRoot().getResources().getConfiguration().getLocales().get(0);
    String label = DashboardFormatter.bucketLabel(bucket, value.period(), locale);
    b.periodLabel.setText(
        switch (value.period()) {
          case DAY, MONTH -> label;
          case WEEK -> b.getRoot().getContext().getString(R.string.statistics_week_of, label);
        });
    b.partialMark.setVisibility(value.isPartial(bucket) ? View.VISIBLE : View.GONE);
    EventCounts counts = bucket.counts();
    b.periodTotal.setText(String.valueOf(counts.total()));
    b.periodBar.setProgress(DashboardFormatter.barPercent(counts.total(), value.maxTotal()));
    b.periodBreakdown.setText(
        b.getRoot()
            .getContext()
            .getString(
                R.string.statistics_breakdown,
                counts.arrivals(),
                counts.departures(),
                counts.noArrivals(),
                counts.reEntries()));
  }

  @Override
  public int getItemCount() {
    return rows.size();
  }

  static final class Holder extends RecyclerView.ViewHolder {
    final ItemStatisticsBucketBinding binding;

    Holder(ItemStatisticsBucketBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
    }
  }
}
