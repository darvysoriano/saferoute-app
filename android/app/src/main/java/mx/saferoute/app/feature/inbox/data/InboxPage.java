package mx.saferoute.app.feature.inbox.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Página de la bandeja; {@code nextCursor} nulo indica que no hay más. */
public record InboxPage(List<InboxEntry> entries, @Nullable String nextCursor) {}
