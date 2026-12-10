package mx.saferoute.app.shared.ui;

import org.jspecify.annotations.Nullable;

/** Navegación al historial desde otra pantalla; la implementa MainActivity. */
public interface HistoryNavigator {

  /** Abre el historial filtrado por el menor indicado (o sin filtro). */
  void openHistory(@Nullable String childId);
}
