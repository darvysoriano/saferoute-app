package mx.saferoute.application.dto;

import java.util.List;
import mx.saferoute.domain.model.notification.NotificationId;
import org.jspecify.annotations.Nullable;

/** Página de la bandeja con cursor (SDD §7.1). {@code nextCursor} es nulo en la última página. */
public record InboxPage(List<InboxItem> items, @Nullable NotificationId nextCursor) {

  public InboxPage {
    items = List.copyOf(items);
  }
}
