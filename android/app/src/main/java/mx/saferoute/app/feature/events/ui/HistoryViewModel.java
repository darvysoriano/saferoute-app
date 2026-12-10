package mx.saferoute.app.feature.events.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.Clock;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.core.auth.CurrentFamilyGroup;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.feature.dashboard.data.DashboardRepository;
import mx.saferoute.app.feature.events.data.HistoryFilter;
import mx.saferoute.app.feature.events.data.HistoryRepository;

/**
 * Historial con filtros y paginación por cursor (RF-052). El menor inicial llega en los argumentos
 * del fragment ({@link HistoryFragment#ARG_CHILD_ID}).
 */
@HiltViewModel
public class HistoryViewModel extends ViewModel {

  private final HistoryRepository history;
  private final DashboardRepository dashboard;
  private final CurrentFamilyGroup currentGroup;
  private final AppExecutors executors;
  private final Clock clock;
  private final MutableLiveData<HistoryUiState> state;

  @Inject
  public HistoryViewModel(
      HistoryRepository history,
      DashboardRepository dashboard,
      CurrentFamilyGroup currentGroup,
      AppExecutors executors,
      Clock clock,
      SavedStateHandle savedState) {
    this.history = history;
    this.dashboard = dashboard;
    this.currentGroup = currentGroup;
    this.executors = executors;
    this.clock = clock;
    String childId = savedState.get(HistoryFragment.ARG_CHILD_ID);
    this.state =
        new MutableLiveData<>(
            HistoryUiState.initial(
                currentGroup.familyGroupId() != null, HistoryFilter.ALL.withChild(childId)));
    loadOptions();
    applyFilter(current().filter());
  }

  public LiveData<HistoryUiState> state() {
    return state;
  }

  public void applyFilter(HistoryFilter filter) {
    String groupId = currentGroup.familyGroupId();
    if (groupId == null) {
      return;
    }
    HistoryUiState loading = current().loading(filter);
    state.setValue(loading);
    long generation = loading.generation();
    executors.io().execute(() -> {
      var page = history.load(groupId, filter, clock.getZone(), null);
      update(now -> now.withPage(generation, page));
    });
  }

  public void refresh() {
    applyFilter(current().filter());
  }

  /** Siguiente página al acercarse al final de la lista. */
  public void loadMore() {
    String groupId = currentGroup.familyGroupId();
    HistoryUiState now = current();
    if (groupId == null || !now.canLoadMore()) {
      return;
    }
    state.setValue(now.loadingMore());
    long generation = now.generation();
    HistoryFilter filter = now.filter();
    String cursor = now.nextCursor();
    executors.io().execute(() -> {
      var page = history.load(groupId, filter, clock.getZone(), cursor);
      update(latest -> latest.withPage(generation, page));
    });
  }

  private void loadOptions() {
    String groupId = currentGroup.familyGroupId();
    if (groupId == null) {
      return;
    }
    executors.io().execute(() -> {
      var children = dashboard.children(groupId);
      var destinations = dashboard.destinations(groupId);
      update(now -> now.withOptions(children, destinations));
    });
  }

  private void update(UnaryOperator<HistoryUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private HistoryUiState current() {
    HistoryUiState value = state.getValue();
    return value == null ? HistoryUiState.initial(false, HistoryFilter.ALL) : value;
  }
}
