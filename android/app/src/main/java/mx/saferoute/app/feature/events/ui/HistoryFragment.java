package mx.saferoute.app.feature.events.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import androidx.annotation.NonNull;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.Chip;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentHistoryBinding;
import mx.saferoute.app.feature.dashboard.data.NamedOption;
import mx.saferoute.app.feature.events.data.EventType;
import mx.saferoute.app.feature.events.data.HistoryFilter;
import mx.saferoute.app.feature.events.data.HistoryRepository;
import mx.saferoute.app.shared.ui.LoadErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Historial de los últimos 30 días (RF-052, RF-051) con filtros por fecha, menor, tipo de evento y
 * destino, orden ascendente o descendente y carga de páginas al desplazarse.
 */
@AndroidEntryPoint
public class HistoryFragment extends Fragment {

  public static final String ARG_CHILD_ID = "childId";

  /** Eventos restantes antes del final a partir de los cuales se pide la página siguiente. */
  private static final int PREFETCH_DISTANCE = 10;

  private static final DateTimeFormatter DAY = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);

  private @Nullable FragmentHistoryBinding binding;
  private HistoryViewModel viewModel;
  private final HistoryAdapter adapter = new HistoryAdapter();
  private Map<Integer, EventType.Category> chipCategories = Map.of();
  private boolean isRendering;

  public static HistoryFragment newInstance(@Nullable String childId) {
    HistoryFragment fragment = new HistoryFragment();
    Bundle args = new Bundle();
    args.putString(ARG_CHILD_ID, childId);
    fragment.setArguments(args);
    return fragment;
  }

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentHistoryBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentHistoryBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
    LinearLayoutManager layout = new LinearLayoutManager(requireContext());
    b.eventList.setLayoutManager(layout);
    b.eventList.setAdapter(adapter);
    b.eventList.addOnScrollListener(
        new RecyclerView.OnScrollListener() {
          @Override
          public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
            if (dy > 0
                && layout.findLastVisibleItemPosition()
                    >= adapter.getItemCount() - PREFETCH_DISTANCE) {
              viewModel.loadMore();
            }
          }
        });
    chipCategories =
        Map.of(
            R.id.chip_arrivals, EventType.Category.ARRIVALS,
            R.id.chip_departures, EventType.Category.DEPARTURES,
            R.id.chip_no_arrivals, EventType.Category.NO_ARRIVALS,
            R.id.chip_re_entries, EventType.Category.RE_ENTRIES,
            R.id.chip_device, EventType.Category.DEVICE,
            R.id.chip_location_queries, EventType.Category.LOCATION_QUERIES);
    chipCategories.forEach((id, category) ->
        b.getRoot().<Chip>findViewById(id).setOnClickListener(v -> apply(filter().toggle(category))));
    b.sortButton.setOnClickListener(v -> apply(filter().withAscending(!filter().isAscending())));
    b.datesButton.setOnClickListener(v -> pickDates());
    b.clearButton.setOnClickListener(v -> apply(HistoryFilter.ALL));
    b.retryButton.setOnClickListener(v -> viewModel.refresh());
    b.childFilter.setOnItemClickListener((parent, item, position, id) ->
        apply(filter().withChild(optionId(currentState().children(), position))));
    b.destinationFilter.setOnItemClickListener((parent, item, position, id) ->
        apply(
            filter()
                .withDestination(
                    optionId(currentState().destinations(), position))));
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    // El RecyclerView se registra como observador del adaptador: soltarlo evita retener la vista.
    if (binding != null) {
      binding.eventList.setAdapter(null);
    }
    binding = null;
  }

  private void render(HistoryUiState state) {
    FragmentHistoryBinding b = requireBinding();
    isRendering = true;
    if (!state.hasGroup()) {
      b.emptyMessage.setVisibility(View.VISIBLE);
      b.emptyMessage.setText(R.string.dashboard_no_group);
      b.filters.setVisibility(View.GONE);
      isRendering = false;
      return;
    }
    HistoryFilter filter = state.filter();
    chipCategories.forEach((id, category) ->
        b.getRoot().<Chip>findViewById(id).setChecked(filter.isSelected(category)));
    b.sortButton.setText(
        filter.isAscending() ? R.string.history_sort_oldest : R.string.history_sort_newest);
    b.datesButton.setText(datesText(filter));
    b.clearButton.setVisibility(filter.isFiltered() ? View.VISIBLE : View.GONE);
    bindOptions(b.childFilter, state.children(), filter.childId(), R.string.history_all_children);
    bindOptions(
        b.destinationFilter,
        state.destinations(),
        filter.destinationId(),
        R.string.history_all_destinations);

    adapter.setNames(state.children(), state.destinations());
    adapter.submitList(state.events());
    b.progress.setVisibility(state.isLoading() || state.isLoadingMore() ? View.VISIBLE : View.GONE);
    b.emptyMessage.setVisibility(state.isEmpty() ? View.VISIBLE : View.GONE);
    b.emptyMessage.setText(
        filter.isFiltered() ? R.string.history_empty_filtered : R.string.history_empty);
    renderBanner(state);
    isRendering = false;
  }

  private void renderBanner(HistoryUiState state) {
    FragmentHistoryBinding b = requireBinding();
    List<String> notes = new ArrayList<>();
    if (state.error() != null) {
      notes.add(
          getString(
              state.isFromCache() ? R.string.history_cached : LoadErrorMessages.of(state.error())));
    }
    if (state.isRangeTruncated()) {
      notes.add(getString(R.string.history_range_truncated));
    }
    b.banner.setVisibility(notes.isEmpty() ? View.GONE : View.VISIBLE);
    b.bannerText.setText(String.join("\n", notes));
    b.retryButton.setVisibility(state.error() != null ? View.VISIBLE : View.GONE);
  }

  /** La primera opción de la lista desplegable es «Todos». */
  private void bindOptions(
      AutoCompleteTextView view,
      List<NamedOption> options,
      @Nullable String selectedId,
      int allText) {
    List<String> labels = new ArrayList<>();
    labels.add(getString(allText));
    options.forEach(option -> labels.add(option.name()));
    view.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, labels));
    String selected = NamedOption.nameOf(options, selectedId);
    view.setText(selected == null ? getString(allText) : selected, false);
  }

  private static @Nullable String optionId(List<NamedOption> options, int position) {
    return position == 0 || position > options.size() ? null : options.get(position - 1).id();
  }

  /** Solo se pueden elegir días dentro de la retención de 30 días. */
  private void pickDates() {
    long now = Instant.now().toEpochMilli();
    long start = Instant.now().minus(HistoryRepository.RETENTION).toEpochMilli();
    MaterialDatePicker<Pair<Long, Long>> picker =
        MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(R.string.history_pick_dates)
            .setCalendarConstraints(
                new CalendarConstraints.Builder()
                    .setStart(start)
                    .setEnd(now)
                    .setValidator(DateValidatorPointForward.from(start))
                    .build())
            .build();
    picker.addOnPositiveButtonClickListener(selection -> {
      if (selection.first != null && selection.second != null) {
        apply(filter().withDates(utcDate(selection.first), utcDate(selection.second)));
      }
    });
    picker.show(getChildFragmentManager(), "history_dates");
  }

  /** El selector devuelve la medianoche UTC del día elegido. */
  private static LocalDate utcDate(long millis) {
    return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
  }

  private String datesText(HistoryFilter filter) {
    if (filter.fromDate() == null && filter.toDate() == null) {
      return getString(R.string.history_last_30_days);
    }
    String from = filter.fromDate() == null ? "…" : DAY.format(filter.fromDate());
    String to = filter.toDate() == null ? "…" : DAY.format(filter.toDate());
    return getString(R.string.history_dates_range, from, to);
  }

  private void apply(HistoryFilter filter) {
    if (!isRendering) {
      viewModel.applyFilter(filter);
    }
  }

  private HistoryFilter filter() {
    return currentState().filter();
  }

  private HistoryUiState currentState() {
    HistoryUiState state = viewModel.state().getValue();
    return state == null ? HistoryUiState.initial(false, HistoryFilter.ALL) : state;
  }

  private FragmentHistoryBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
