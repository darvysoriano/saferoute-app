package mx.saferoute.app.feature.destinations.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputLayout;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentDestinationEditorBinding;
import mx.saferoute.app.feature.children.data.Child;
import mx.saferoute.app.feature.destinations.data.Destination;
import mx.saferoute.app.feature.destinations.data.DestinationForm;
import mx.saferoute.app.shared.ui.Navigator;
import org.jspecify.annotations.Nullable;

/**
 * Editor de destinos por coordenadas (RF-020 a RF-024, RF-028). La búsqueda de direcciones y el
 * mapa llegarán con el geocodificador (SDD §11); por ahora la ubicación se escribe a mano.
 */
@AndroidEntryPoint
public class DestinationEditorFragment extends Fragment {

  public static final String ARG_DESTINATION_ID = "destinationId";

  private @Nullable FragmentDestinationEditorBinding binding;
  private DestinationsViewModel viewModel;
  private @Nullable String destinationId;
  private boolean isFilled;

  public static DestinationEditorFragment newInstance(@Nullable String destinationId) {
    DestinationEditorFragment fragment = new DestinationEditorFragment();
    Bundle args = new Bundle();
    args.putString(ARG_DESTINATION_ID, destinationId);
    fragment.setArguments(args);
    return fragment;
  }

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentDestinationEditorBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentDestinationEditorBinding b = requireBinding();
    viewModel = new ViewModelProvider(requireActivity()).get(DestinationsViewModel.class);
    destinationId = getArguments() == null ? null : getArguments().getString(ARG_DESTINATION_ID);
    b.radiusSlider.setValueFrom(DestinationForm.MIN_RADIUS);
    b.radiusSlider.setValueTo(DestinationForm.MAX_RADIUS);
    b.radiusSlider.setStepSize(50);
    b.radiusSlider.addOnChangeListener((slider, value, fromUser) -> showRadius((int) value));
    for (DayOfWeek day : DayOfWeek.values()) {
      Chip chip = new Chip(requireContext());
      chip.setText(ScheduleFormatter.shortName(day, Locale.getDefault()));
      chip.setCheckable(true);
      chip.setTag(day);
      b.daysGroup.addView(chip);
    }
    b.saveButton.setOnClickListener(v -> save());
    b.cancelButton.setOnClickListener(v -> close());
    viewModel.saved().observe(getViewLifecycleOwner(), saved -> {
      if (Boolean.TRUE.equals(saved)) {
        viewModel.consumeSaved();
        close();
      }
    });
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    if (savedInstanceState == null) {
      fill(DestinationForm.empty(ZoneId.systemDefault().getId()));
    }
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    binding = null;
  }

  private void render(DestinationsUiState state) {
    FragmentDestinationEditorBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    b.saveButton.setEnabled(!state.isLoading());
    b.message.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
    if (state.error() != null) {
      b.message.setText(state.error());
    }
    Set<String> checked = checkedChildren();
    b.childrenGroup.removeAllViews();
    for (Child child : state.children()) {
      Chip chip = new Chip(requireContext());
      chip.setText(child.displayName());
      chip.setCheckable(true);
      chip.setTag(child.childId());
      chip.setChecked(checked.contains(child.childId()));
      b.childrenGroup.addView(chip);
    }
    if (!isFilled && destinationId != null) {
      Destination destination = state.find(destinationId);
      if (destination != null) {
        fill(DestinationForm.of(destination));
        isFilled = true;
      }
    }
  }

  private void fill(DestinationForm form) {
    FragmentDestinationEditorBinding b = requireBinding();
    set(b.nameLayout, form.name());
    set(b.addressLayout, form.address() == null ? "" : form.address());
    set(b.latitudeLayout, form.latitude());
    set(b.longitudeLayout, form.longitude());
    b.radiusSlider.setValue(form.radiusMeters());
    showRadius(form.radiusMeters());
    set(b.startLayout, form.schedule().windowStart());
    set(b.endLayout, form.schedule().windowEnd());
    set(b.expectedLayout, form.schedule().expectedArrival());
    set(b.toleranceLayout, String.valueOf(form.schedule().toleranceMinutes()));
    b.timeZone.setText(getString(R.string.destination_time_zone, form.timeZoneId()));
    b.timeZone.setTag(form.timeZoneId());
    for (int i = 0; i < b.daysGroup.getChildCount(); i++) {
      Chip chip = (Chip) b.daysGroup.getChildAt(i);
      chip.setChecked(form.schedule().days().contains((DayOfWeek) chip.getTag()));
    }
    for (int i = 0; i < b.childrenGroup.getChildCount(); i++) {
      Chip chip = (Chip) b.childrenGroup.getChildAt(i);
      chip.setChecked(form.childIds().contains((String) chip.getTag()));
    }
    b.childrenGroup.setTag(new LinkedHashSet<>(form.childIds()));
  }

  private void save() {
    FragmentDestinationEditorBinding b = requireBinding();
    Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
    for (int i = 0; i < b.daysGroup.getChildCount(); i++) {
      Chip chip = (Chip) b.daysGroup.getChildAt(i);
      if (chip.isChecked()) {
        days.add((DayOfWeek) chip.getTag());
      }
    }
    int tolerance;
    try {
      tolerance = Integer.parseInt(text(b.toleranceLayout).trim());
    } catch (NumberFormatException e) {
      tolerance = -1;
    }
    Object zone = b.timeZone.getTag();
    DestinationForm form =
        new DestinationForm(
            text(b.nameLayout),
            "school",
            text(b.addressLayout),
            text(b.latitudeLayout),
            text(b.longitudeLayout),
            (int) b.radiusSlider.getValue(),
            zone == null ? ZoneId.systemDefault().getId() : zone.toString(),
            checkedChildren(),
            new DestinationForm.Schedule(
                days, text(b.startLayout), text(b.endLayout), text(b.expectedLayout), tolerance));
    Map<DestinationForm.Field, DestinationForm.Problem> problems = viewModel.save(destinationId, form);
    // Si se guardó, el editor ya pudo cerrarse (Navigation saca el destino de inmediato).
    if (binding != null) {
      showProblems(problems);
    }
  }

  private void showProblems(Map<DestinationForm.Field, DestinationForm.Problem> problems) {
    FragmentDestinationEditorBinding b = requireBinding();
    error(b.nameLayout, problems.get(DestinationForm.Field.NAME));
    error(b.latitudeLayout, problems.get(DestinationForm.Field.LATITUDE));
    error(b.longitudeLayout, problems.get(DestinationForm.Field.LONGITUDE));
    error(b.startLayout, problems.get(DestinationForm.Field.WINDOW));
    error(b.expectedLayout, problems.get(DestinationForm.Field.EXPECTED_ARRIVAL));
    error(b.toleranceLayout, problems.get(DestinationForm.Field.TOLERANCE));
    b.childrenError.setVisibility(problems.containsKey(DestinationForm.Field.CHILDREN) ? View.VISIBLE : View.GONE);
    b.daysError.setVisibility(problems.containsKey(DestinationForm.Field.DAYS) ? View.VISIBLE : View.GONE);
  }

  private void error(TextInputLayout layout, DestinationForm.@Nullable Problem problem) {
    layout.setError(problem == null ? null : getString(message(problem)));
  }

  @StringRes
  static int message(DestinationForm.Problem problem) {
    return switch (problem) {
      case REQUIRED -> R.string.field_required;
      case OUT_OF_RANGE -> R.string.field_out_of_range;
      case INVALID_FORMAT -> R.string.field_invalid_format;
      case OUTSIDE_WINDOW -> R.string.field_outside_window;
    };
  }

  private Set<String> checkedChildren() {
    FragmentDestinationEditorBinding b = requireBinding();
    Set<String> ids = new LinkedHashSet<>();
    if (b.childrenGroup.getChildCount() == 0 && b.childrenGroup.getTag() instanceof Set<?> pending) {
      pending.forEach(id -> ids.add(id.toString()));
      return ids;
    }
    for (int i = 0; i < b.childrenGroup.getChildCount(); i++) {
      Chip chip = (Chip) b.childrenGroup.getChildAt(i);
      if (chip.isChecked()) {
        ids.add((String) chip.getTag());
      }
    }
    return ids;
  }

  private void showRadius(int meters) {
    requireBinding().radiusLabel.setText(getString(R.string.destination_radius, meters));
  }

  private void close() {
    if (requireActivity() instanceof Navigator navigator) {
      navigator.back();
    }
  }

  private static void set(TextInputLayout layout, String value) {
    if (layout.getEditText() != null) {
      layout.getEditText().setText(value);
    }
  }

  private static String text(TextInputLayout layout) {
    return layout.getEditText() == null || layout.getEditText().getText() == null
        ? ""
        : layout.getEditText().getText().toString();
  }

  private FragmentDestinationEditorBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
