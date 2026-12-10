package mx.saferoute.app.feature.inbox.data;

import java.io.IOException;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.network.RemoteException;
import mx.saferoute.app.core.notifications.NameDirectory;
import org.jspecify.annotations.Nullable;

/** Bandeja de avisos del tutor y su marca de lectura (RF-038 a RF-040). Métodos bloqueantes. */
@Singleton
public class InboxRepository {

  static final int PAGE_SIZE = 30;

  private final InboxRemote remote;
  private final NameDirectory names;

  @Inject
  public InboxRepository(InboxRemote remote, NameDirectory names) {
    this.remote = remote;
    this.names = names;
  }

  public Outcome<InboxPage> page(@Nullable String cursor) {
    try {
      return Outcome.success(InboxMapper.toModel(remote.inbox(cursor, PAGE_SIZE), names));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** Idempotente en el servidor: marcar dos veces no cambia la primera hora de lectura. */
  public Outcome<Boolean> markRead(String notificationId) {
    try {
      remote.markRead(notificationId);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }
}
