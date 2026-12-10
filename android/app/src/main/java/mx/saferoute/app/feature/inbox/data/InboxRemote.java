package mx.saferoute.app.feature.inbox.data;

import java.io.IOException;
import mx.saferoute.app.core.network.ApiCalls;
import mx.saferoute.app.feature.inbox.data.InboxDtos.InboxDto;
import org.jspecify.annotations.Nullable;

/** Fuente remota de la bandeja; aísla Retrofit del repositorio. */
public interface InboxRemote {

  InboxDto inbox(@Nullable String cursor, int limit) throws IOException;

  void markRead(String notificationId) throws IOException;

  static InboxRemote of(InboxApi api) {
    return new InboxRemote() {
      @Override
      public InboxDto inbox(@Nullable String cursor, int limit) throws IOException {
        return ApiCalls.execute(api.inbox(cursor, limit));
      }

      @Override
      public void markRead(String notificationId) throws IOException {
        ApiCalls.executeEmpty(api.markRead(notificationId));
      }
    };
  }
}
