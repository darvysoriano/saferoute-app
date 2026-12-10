package mx.saferoute.app.feature.inbox.ui;

import java.util.List;
import mx.saferoute.app.feature.inbox.data.InboxEntry;
import org.jspecify.annotations.Nullable;

/** Avisos cargados, cursor de la página siguiente y error con reintento. */
public record InboxUiState(
    boolean isLoading, List<InboxEntry> entries, @Nullable String nextCursor, @Nullable Integer error) {

  public static final InboxUiState INITIAL = new InboxUiState(false, List.of(), null, null);

  public InboxUiState loading() {
    return new InboxUiState(true, entries, nextCursor, null);
  }

  public InboxUiState failed(int message) {
    return new InboxUiState(false, entries, nextCursor, message);
  }

  public InboxUiState with(List<InboxEntry> newEntries, @Nullable String cursor) {
    return new InboxUiState(false, List.copyOf(newEntries), cursor, null);
  }

  public boolean hasMore() {
    return nextCursor != null;
  }

  public long unreadCount() {
    return entries.stream().filter(entry -> !entry.isRead()).count();
  }
}
