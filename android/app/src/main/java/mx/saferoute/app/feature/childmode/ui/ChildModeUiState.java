package mx.saferoute.app.feature.childmode.ui;

import java.time.Instant;
import mx.saferoute.app.feature.childmode.data.DeviceSession;
import mx.saferoute.app.feature.childmode.data.PermissionSnapshot;
import org.jspecify.annotations.Nullable;

/** Estado del modo menor: vinculación, permisos (RF-017) y último latido. */
public record ChildModeUiState(
    boolean isLoading,
    @Nullable DeviceSession session,
    @Nullable PermissionSnapshot permissions,
    @Nullable Instant lastHeartbeat,
    @Nullable Integer error,
    @Nullable Integer info) {

  public static final ChildModeUiState INITIAL = new ChildModeUiState(false, null, null, null, null, null);

  public ChildModeUiState loading() {
    return new ChildModeUiState(true, session, permissions, lastHeartbeat, null, null);
  }

  public ChildModeUiState refreshed(
      @Nullable DeviceSession newSession, PermissionSnapshot snapshot, @Nullable Instant heartbeat) {
    return new ChildModeUiState(false, newSession, snapshot, heartbeat, error, info);
  }

  public ChildModeUiState failed(int message) {
    return new ChildModeUiState(false, session, permissions, lastHeartbeat, message, null);
  }

  public ChildModeUiState informed(int message) {
    return new ChildModeUiState(false, session, permissions, lastHeartbeat, null, message);
  }
}
