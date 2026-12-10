package mx.saferoute.app.feature.family.ui;

import mx.saferoute.app.feature.family.data.GroupDetail;
import org.jspecify.annotations.Nullable;

/** Tutores del grupo activo y el enlace de invitación por compartir (RF-011, RF-012). */
public record FamilyUiState(
    boolean isLoading,
    @Nullable GroupDetail group,
    boolean isOwner,
    @Nullable String inviteUrl,
    @Nullable Integer error) {

  public static final FamilyUiState INITIAL = new FamilyUiState(false, null, false, null, null);

  public FamilyUiState loading() {
    return new FamilyUiState(true, group, isOwner, null, null);
  }

  public FamilyUiState loaded(GroupDetail detail, boolean owner) {
    return new FamilyUiState(false, detail, owner, null, null);
  }

  public FamilyUiState invited(String url) {
    return new FamilyUiState(false, group, isOwner, url, null);
  }

  public FamilyUiState failed(int message) {
    return new FamilyUiState(false, group, isOwner, null, message);
  }

  public FamilyUiState inviteShown() {
    return new FamilyUiState(isLoading, group, isOwner, null, error);
  }
}
