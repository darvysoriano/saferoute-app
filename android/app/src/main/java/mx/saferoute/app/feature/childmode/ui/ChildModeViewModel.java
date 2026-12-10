package mx.saferoute.app.feature.childmode.ui;

import android.os.Build;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.BuildConfig;
import mx.saferoute.app.R;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos;
import mx.saferoute.app.feature.childmode.data.ChildModeRepository;
import mx.saferoute.app.feature.childmode.data.ChildModeScheduler;
import mx.saferoute.app.feature.childmode.data.DeviceSessionStore;
import mx.saferoute.app.feature.childmode.data.PermissionChecker;
import mx.saferoute.app.shared.ui.ErrorMessages;

/**
 * Modo menor: vinculación con el código o QR (RF-015), asistente de permisos (RF-017), aviso
 * permanente (RF-018) y latido inmediato al conceder un permiso.
 */
@HiltViewModel
public class ChildModeViewModel extends ViewModel {

  static final int CODE_LENGTH = 6;

  private final ChildModeRepository repository;
  private final DeviceSessionStore sessions;
  private final PermissionChecker permissions;
  private final ChildModeScheduler scheduler;
  private final AppExecutors executors;
  private final MutableLiveData<ChildModeUiState> state = new MutableLiveData<>(ChildModeUiState.INITIAL);

  @Inject
  public ChildModeViewModel(
      ChildModeRepository repository,
      DeviceSessionStore sessions,
      PermissionChecker permissions,
      ChildModeScheduler scheduler,
      AppExecutors executors) {
    this.repository = repository;
    this.sessions = sessions;
    this.permissions = permissions;
    this.scheduler = scheduler;
    this.executors = executors;
  }

  public LiveData<ChildModeUiState> state() {
    return state;
  }

  /** Devuelve el error de validación o nulo si se envió. */
  public @org.jspecify.annotations.Nullable Integer pair(String code) {
    String normalized = ChildModeRepository.normalize(code);
    if (normalized.length() != CODE_LENGTH) {
      return R.string.child_pair_code_invalid;
    }
    state.setValue(current().loading());
    ChildModeDtos.DeviceInfo device = new ChildModeDtos.DeviceInfo();
    device.manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
    device.model = Build.MODEL == null ? "" : Build.MODEL;
    device.osVersion = String.valueOf(Build.VERSION.SDK_INT);
    device.appVersion = BuildConfig.VERSION_NAME;
    executors.io().execute(() -> {
      Outcome<?> outcome = repository.pair(normalized, device);
      if (outcome.isSuccess()) {
        scheduler.startHeartbeat();
        scheduler.heartbeatNow();
        scheduler.syncGeofences();
        update(now -> now.refreshed(sessions.session(), permissions.snapshot(), sessions.lastHeartbeat()));
      } else {
        update(now -> now.failed(ErrorMessages.of(outcome)));
      }
    });
    return null;
  }

  /** Relee permisos y sesión (al volver de Ajustes o de un diálogo de permisos). */
  public void refresh() {
    state.setValue(current().refreshed(sessions.session(), permissions.snapshot(), sessions.lastHeartbeat()));
  }

  /** Inicia el latido y avisa al tutor del estado actual; se llama al mostrar el modo menor. */
  public void start() {
    if (sessions.session() != null) {
      scheduler.startHeartbeat();
      scheduler.flushEvents();
    }
    refresh();
  }

  public void sendStatusNow() {
    scheduler.heartbeatNow();
    scheduler.syncGeofences(); // Tras conceder un permiso, registra las geocercas pendientes.
    state.setValue(current().informed(R.string.child_status_sent));
  }

  private void update(UnaryOperator<ChildModeUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private ChildModeUiState current() {
    ChildModeUiState value = state.getValue();
    return value == null ? ChildModeUiState.INITIAL : value;
  }
}
