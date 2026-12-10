package mx.saferoute.app.feature.settings.ui;

import java.util.List;
import mx.saferoute.app.core.account.Preference;
import mx.saferoute.app.core.account.Profile;
import org.jspecify.annotations.Nullable;

/** Perfil y preferencias globales de aviso (RF-053, RF-054). */
public record SettingsUiState(
    boolean isLoading,
    @Nullable Profile profile,
    List<Preference> preferences,
    @Nullable Integer error,
    @Nullable Integer info) {

  public static final SettingsUiState INITIAL = new SettingsUiState(false, null, List.of(), null, null);

  public SettingsUiState loading() {
    return new SettingsUiState(true, profile, preferences, null, null);
  }

  public SettingsUiState loaded(@Nullable Profile newProfile, List<Preference> newPreferences) {
    return new SettingsUiState(
        false, newProfile != null ? newProfile : profile, List.copyOf(newPreferences), null, null);
  }

  public SettingsUiState failed(int message) {
    return new SettingsUiState(false, profile, preferences, message, null);
  }

  public SettingsUiState informed(int message) {
    return new SettingsUiState(false, profile, preferences, null, message);
  }

  /** Solo las preferencias globales: las de cada destino se editan en el destino. */
  public List<Preference> globalPreferences() {
    return preferences.stream().filter(p -> p.destinationId() == null).toList();
  }
}
