package mx.saferoute.app.feature.inbox.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.feature.inbox.data.InboxEntry;
import mx.saferoute.app.feature.inbox.data.InboxRepository;
import mx.saferoute.app.shared.ui.ErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Bandeja de Eventos (RF-038 a RF-040): primera página, páginas siguientes y marca de lectura al
 * abrir un aviso. Al llegar desde una notificación, marca como leído el aviso de ese evento.
 */
@HiltViewModel
public class InboxViewModel extends ViewModel {

  private final InboxRepository repository;
  private final AppExecutors executors;
  private final Clock clock;
  private final MutableLiveData<InboxUiState> state = new MutableLiveData<>(InboxUiState.INITIAL);
  private @Nullable String pendingSafetyEventId;

  @Inject
  public InboxViewModel(InboxRepository repository, AppExecutors executors, Clock clock) {
    this.repository = repository;
    this.executors = executors;
    this.clock = clock;
  }

  public LiveData<InboxUiState> state() {
    return state;
  }

  /** {@code safetyEventId}: evento de la notificación que abrió la pantalla, o nulo. */
  public void load(@Nullable String safetyEventId) {
    if (safetyEventId != null) {
      pendingSafetyEventId = safetyEventId;
    }
    state.setValue(current().loading());
    executors.io().execute(() -> {
      var outcome = repository.page(null);
      update(now ->
          outcome.value() == null
              ? now.failed(ErrorMessages.of(outcome))
              : now.with(outcome.value().entries(), outcome.value().nextCursor()));
      if (outcome.value() != null) {
        markPendingRead(outcome.value().entries());
      }
    });
  }

  public void loadMore() {
    InboxUiState now = current();
    String cursor = now.nextCursor();
    if (cursor == null || now.isLoading()) {
      return;
    }
    state.setValue(now.loading());
    executors.io().execute(() -> {
      var outcome = repository.page(cursor);
      update(latest -> {
        if (outcome.value() == null) {
          return latest.failed(ErrorMessages.of(outcome));
        }
        List<InboxEntry> merged = new ArrayList<>(latest.entries());
        merged.addAll(outcome.value().entries());
        return latest.with(merged, outcome.value().nextCursor());
      });
    });
  }

  /** Marca el aviso como leído en la lista de inmediato y lo confirma con el servidor. */
  public void open(InboxEntry entry) {
    if (entry.isRead()) {
      return;
    }
    replace(entry.notificationId());
    executors.io().execute(() -> repository.markRead(entry.notificationId()));
  }

  private void markPendingRead(List<InboxEntry> entries) {
    String target = pendingSafetyEventId;
    if (target == null) {
      return;
    }
    pendingSafetyEventId = null;
    for (InboxEntry entry : entries) {
      if (entry.safetyEventId().equals(target) && !entry.isRead()) {
        executors.main().execute(() -> replace(entry.notificationId()));
        repository.markRead(entry.notificationId());
      }
    }
  }

  private void replace(String notificationId) {
    InboxUiState now = current();
    List<InboxEntry> updated = new ArrayList<>();
    for (InboxEntry entry : now.entries()) {
      updated.add(entry.notificationId().equals(notificationId) ? entry.markedRead(clock.instant()) : entry);
    }
    state.setValue(new InboxUiState(now.isLoading(), List.copyOf(updated), now.nextCursor(), now.error()));
  }

  private void update(UnaryOperator<InboxUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private InboxUiState current() {
    InboxUiState value = state.getValue();
    return value == null ? InboxUiState.INITIAL : value;
  }
}
