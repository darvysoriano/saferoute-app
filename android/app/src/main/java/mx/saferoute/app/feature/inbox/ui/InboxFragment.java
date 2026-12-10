package mx.saferoute.app.feature.inbox.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import dagger.hilt.android.AndroidEntryPoint;
import mx.saferoute.app.R;
import mx.saferoute.app.databinding.FragmentListBinding;
import mx.saferoute.app.shared.ui.HistoryNavigator;
import org.jspecify.annotations.Nullable;

/**
 * Eventos: avisos recibidos con su estado de lectura (RF-038 a RF-040). Al tocar uno se marca
 * leído y se abre el historial del menor. La notificación push llega aquí por el deep link
 * {@code saferoute://events/{safetyEventId}}.
 */
@AndroidEntryPoint
public class InboxFragment extends Fragment {

  public static final String ARG_SAFETY_EVENT_ID = "safetyEventId";

  private @Nullable FragmentListBinding binding;
  private InboxViewModel viewModel;
  private InboxAdapter adapter;

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
    binding = FragmentListBinding.inflate(inflater, container, false);
    return binding.getRoot();
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    FragmentListBinding b = requireBinding();
    viewModel = new ViewModelProvider(this).get(InboxViewModel.class);
    adapter =
        new InboxAdapter(
            entry -> {
              viewModel.open(entry);
              if (requireActivity() instanceof HistoryNavigator navigator) {
                navigator.openHistory(entry.childId());
              }
            });
    b.list.setAdapter(adapter);
    b.title.setText(R.string.inbox_title);
    b.addButton.setText(R.string.action_refresh);
    b.addButton.setOnClickListener(v -> viewModel.load(null));
    b.secondaryButton.setText(R.string.inbox_load_more);
    b.secondaryButton.setOnClickListener(v -> viewModel.loadMore());
    viewModel.state().observe(getViewLifecycleOwner(), this::render);
    if (savedInstanceState == null) {
      Bundle args = getArguments();
      viewModel.load(args == null ? null : args.getString(ARG_SAFETY_EVENT_ID));
    }
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    if (binding != null) {
      binding.list.setAdapter(null);
    }
    binding = null;
  }

  private void render(InboxUiState state) {
    FragmentListBinding b = requireBinding();
    b.progress.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
    adapter.submitList(state.entries());
    b.secondaryButton.setVisibility(state.hasMore() ? View.VISIBLE : View.GONE);
    long unread = state.unreadCount();
    b.title.setText(
        unread == 0
            ? getString(R.string.inbox_title)
            : getResources().getQuantityString(R.plurals.inbox_title_unread, (int) unread, (int) unread));
    Integer message = state.error();
    if (message == null && !state.isLoading() && state.entries().isEmpty()) {
      message = R.string.inbox_empty;
    }
    b.message.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) {
      b.message.setText(message);
    }
  }

  private FragmentListBinding requireBinding() {
    if (binding == null) {
      throw new IllegalStateException("Vista destruida");
    }
    return binding;
  }
}
