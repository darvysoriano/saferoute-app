package mx.saferoute.app.feature.dashboard.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.Clock;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.feature.dashboard.data.DashboardRepository;
import mx.saferoute.app.feature.dashboard.data.StatisticsPeriod;

/** Carga el panel y las estadísticas en segundo plano; "hoy" es el día en la zona del teléfono. */
@HiltViewModel
public class DashboardViewModel extends ViewModel {

  private final DashboardRepository repository;
  private final CurrentFamilyGroup currentGroup;
  private final AppExecutors executors;
  private final Clock clock;
  private final MutableLiveData<DashboardUiState> state;

  @Inject
  public DashboardViewModel(
      DashboardRepository repository,
      CurrentFamilyGroup currentGroup,
      AppExecutors executors,
      Clock clock) {
    this.repository = repository;
    this.currentGroup = currentGroup;
    this.executors = executors;
    this.clock = clock;
    this.state = new MutableLiveData<>(DashboardUiState.initial(currentGroup.familyGroupId() != null));
    refresh();
  }

  public LiveData<DashboardUiState> state() {
    return state;
  }

  public void refresh() {
    String groupId = currentGroup.familyGroupId();
    DashboardUiState current = current();
    if (groupId == null) {
      state.setValue(DashboardUiState.initial(false));
      return;
    }
    state.setValue(current.loading().loadingStatistics(current.period()));
    StatisticsPeriod period = current.period();
    executors.io().execute(() -> {
      var dashboard = repository.loadDashboard(groupId, clock.getZone());
      update(now -> now.withDashboard(dashboard));
      var statistics = repository.loadStatistics(groupId, period, clock.getZone(), null, null);
      update(now -> now.withStatistics(period, statistics));
    });
  }

  public void selectPeriod(StatisticsPeriod period) {
    String groupId = currentGroup.familyGroupId();
    if (groupId == null || period == current().period()) {
      return;
    }
    state.setValue(current().loadingStatistics(period));
    executors.io().execute(() -> {
      var statistics = repository.loadStatistics(groupId, period, clock.getZone(), null, null);
      update(now -> now.withStatistics(period, statistics));
    });
  }

  /**
   * Aplica el cambio en el hilo principal sobre el estado vigente en ese momento: así un resultado
   * no pisa otro que llegó antes.
   */
  private void update(UnaryOperator<DashboardUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private DashboardUiState current() {
    DashboardUiState value = state.getValue();
    return value == null ? DashboardUiState.initial(false) : value;
  }
}
