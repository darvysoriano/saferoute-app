package mx.saferoute.app.feature.dashboard.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentDashboardBinding;
import mx.saferoute.app.feature.dashboard.data.Dashboard;
import mx.saferoute.app.feature.dashboard.data.EventCounts;
import mx.saferoute.app.feature.dashboard.data.Statistics;
import mx.saferoute.app.feature.dashboard.data.StatisticsPeriod;
import mx.saferoute.app.shared.ui.HistoryNavigator;
import mx.saferoute.app.shared.ui.LoadErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Pantalla Inicio del tutor: eventos de hoy, estado de cada menor y de su dispositivo (RF-043) y
 * estadísticas por día, semana o mes de los últimos 30 días (RF-055).
 */
@AndroidEntryPoint
public class DashboardFragment extends Fragment {

  private @Nullable FragmentDashboardBinding binding;
  private DashboardViewModel viewModel;
  private ChildStatusAdapter childAdapter;
  private final StatisticsAdapter statisticsAdapter = new StatisticsAdapter();

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentDashboardBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentDashboardBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);
    childAdapter =
        new ChildStatusAdapter(child -> {
          if (requireActivity() instanceof HistoryNavigator navigator) {
            navigator.openHistory(child.childId());
          }
        });
    b.childList.setAdapter(childAdapter);
    b.statisticsList.setAdapter(statisticsAdapter);
    b.refreshButton.setOnClickListener(v -> viewModel.refresh());
    b.inboxButton.setOnClickListener(v -> {
      if (requireActivity() instanceof mx.saferoute.app.shared.ui.Navigator navigator) {
        navigator.openInbox();
      }
    });
    b.periodGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
      if (checkedIds.contains(R.id.period_week)) {
        viewModel.selectPeriod(StatisticsPeriod.WEEK);
      } else if (checkedIds.contains(R.id.period_month)) {
        viewModel.selectPeriod(StatisticsPeriod.MONTH);
      } else {
        viewModel.selectPeriod(StatisticsPeriod.DAY);
      }
    });
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    // El RecyclerView se registra como observador del adaptador: soltarlo evita retener la vista.
    if (binding != null) {
      binding.childList.setAdapter(null);
      binding.statisticsList.setAdapter(null);
    }
    binding = null;
  }

  private void render(DashboardUiState state) {
    FragmentDashboardBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    b.noGroupMessage.setVisibility(state.hasGroup() ? View.GONE : View.VISIBLE);
    b.content.setVisibility(state.hasGroup() ? View.VISIBLE : View.GONE);
    if (!state.hasGroup()) {
      return;
    }
    renderBanner(state);
    Dashboard dashboard = state.dashboard();
    if (dashboard != null) {
      renderToday(dashboard.today());
      childAdapter.submitList(dashboard.children());
    }
    b.emptyMessage.setVisibility(state.isEmpty() ? View.VISIBLE : View.GONE);
    b.emptyMessage.setText(R.string.dashboard_no_children);
    renderStatistics(state);
  }

  private void renderBanner(DashboardUiState state) {
    FragmentDashboardBinding b = requireBinding();
    Dashboard dashboard = state.dashboard();
    if (state.error() == null) {
      b.banner.setVisibility(View.GONE);
      return;
    }
    b.banner.setVisibility(View.VISIBLE);
    if (state.isFromCache() && dashboard != null) {
      b.banner.setText(
          getString(
              R.string.dashboard_cached,
              DashboardFormatter.minutesSince(dashboard.fetchedAt(), Instant.now())));
    } else {
      b.banner.setText(LoadErrorMessages.of(state.error()));
    }
  }

  private void renderToday(EventCounts today) {
    FragmentDashboardBinding b = requireBinding();
    b.todayTotal.setText(getString(R.string.dashboard_today_total, today.total()));
    b.todayArrivals.setText(String.valueOf(today.arrivals()));
    b.todayDepartures.setText(String.valueOf(today.departures()));
    b.todayNoArrivals.setText(String.valueOf(today.noArrivals()));
    b.todayReEntries.setText(String.valueOf(today.reEntries()));
  }

  private void renderStatistics(DashboardUiState state) {
    FragmentDashboardBinding b = requireBinding();
    int checked =
        switch (state.period()) {
          case DAY -> R.id.period_day;
          case WEEK -> R.id.period_week;
          case MONTH -> R.id.period_month;
        };
    if (b.periodGroup.getCheckedChipId() != checked) {
      b.periodGroup.check(checked);
    }
    b.statisticsProgress.setVisibility(state.isStatisticsLoading() ? View.VISIBLE : View.GONE);
    Statistics statistics = state.statistics();
    statisticsAdapter.submit(statistics);
    if (statistics != null) {
      b.statisticsNote.setText(
          getString(
              R.string.statistics_available_from,
              DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                  .format(statistics.availableFrom().atZone(ZoneId.systemDefault()))));
    } else if (state.statisticsError() != null) {
      b.statisticsNote.setText(LoadErrorMessages.of(state.statisticsError()));
    } else {
      b.statisticsNote.setText("");
    }
  }

  private FragmentDashboardBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
