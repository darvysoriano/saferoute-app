package mx.saferoute.app;

import android.net.Uri;
import android.os.Bundle;
import java.util.List;
import mx.saferoute.app.feature.auth.ui.AccountLinkFragment;
import mx.saferoute.app.feature.inbox.ui.InboxFragment;
import org.jspecify.annotations.Nullable;

/**
 * Resuelve los deep links {@code saferoute://} que abren un destino del grafo (SDD §5.3). Las
 * invitaciones y la vinculación no abren un destino: las atiende MainViewModel.
 */
final class DeepLinks {

  /** Destino del grafo y sus argumentos. */
  record Target(int destination, Bundle args) {}

  private DeepLinks() {}

  static @Nullable Target resolve(Uri link) {
    String host = link.getHost() == null ? "" : link.getHost();
    List<String> segments = link.getPathSegments();
    if ("events".equals(host) && segments.size() == 1) {
      Bundle args = new Bundle();
      args.putString(InboxFragment.ARG_SAFETY_EVENT_ID, segments.get(0));
      return new Target(R.id.inbox, args);
    }
    if ("auth".equals(host) && segments.size() == 1) {
      String action = segments.get(0);
      String token = link.getQueryParameter("token");
      boolean isKnown =
          AccountLinkFragment.ACTION_VERIFY_EMAIL.equals(action)
              || AccountLinkFragment.ACTION_RESET_PASSWORD.equals(action);
      return isKnown && token != null ? new Target(R.id.account_link, AccountLinkFragment.args(action, token)) : null;
    }
    return null;
  }
}
