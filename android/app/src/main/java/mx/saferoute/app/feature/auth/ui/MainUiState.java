package mx.saferoute.app.feature.auth.ui;

import java.util.List;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.feature.family.data.FamilyGroup;
import org.jspecify.annotations.Nullable;

/** Estado del flujo principal: pantalla, perfil, grupos y error con reintento. */
public record MainUiState(
    AppScreen screen,
    @Nullable Profile profile,
    List<FamilyGroup> groups,
    boolean isBusy,
    @Nullable Integer error) {

  public static final MainUiState INITIAL = new MainUiState(AppScreen.LOADING, null, List.of(), false, null);

  public MainUiState busy() {
    return new MainUiState(screen, profile, groups, true, null);
  }

  public MainUiState at(AppScreen next) {
    return new MainUiState(next, profile, groups, false, null);
  }

  public MainUiState failed(int message) {
    return new MainUiState(screen, profile, groups, false, message);
  }
}
