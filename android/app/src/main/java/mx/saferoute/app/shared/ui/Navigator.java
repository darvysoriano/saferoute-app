package mx.saferoute.app.shared.ui;

import org.jspecify.annotations.Nullable;

/** Navegación del modo tutor; la implementa MainActivity. */
public interface Navigator extends HistoryNavigator {

  /** Editor de destinos: nuevo si {@code destinationId} es nulo. */
  void openDestinationEditor(@Nullable String destinationId);

  void openFamily();

  /** Eventos: bandeja de avisos del tutor (RF-038 a RF-040). */
  void openInbox();

  void switchGroup();

  void back();
}
