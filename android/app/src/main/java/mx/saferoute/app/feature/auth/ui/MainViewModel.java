package mx.saferoute.app.feature.auth.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import java.util.function.UnaryOperator;
import javax.inject.Inject;
import mx.saferoute.app.R;
import mx.saferoute.app.core.account.AccountRepository;
import mx.saferoute.app.core.account.Profile;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.feature.childmode.data.DeviceSessionStore;
import mx.saferoute.app.feature.family.data.FamilyGroup;
import mx.saferoute.app.feature.family.data.FamilyRepository;
import mx.saferoute.app.shared.ui.ErrorMessages;
import org.jspecify.annotations.Nullable;

/**
 * Flujo de arranque del modo tutor (SDD §5.3): sin sesión → inicio de sesión; consentimiento
 * pendiente → aviso de privacidad (RF-061); varios grupos sin elegir → selector (RF-013); si no,
 * Inicio. Sin red y con un grupo ya elegido, entra a Inicio con la caché.
 */
@HiltViewModel
public class MainViewModel extends ViewModel {

  private final AccountRepository account;
  private final FamilyRepository family;
  private final SessionManager session;
  private final DeviceSessionStore deviceSession;
  private final AppExecutors executors;
  private final MutableLiveData<MainUiState> state = new MutableLiveData<>(MainUiState.INITIAL);
  private final MutableLiveData<@Nullable Integer> notices = new MutableLiveData<>(null);
  private @Nullable String pairingCode;

  @Inject
  public MainViewModel(
      AccountRepository account,
      FamilyRepository family,
      SessionManager session,
      DeviceSessionStore deviceSession,
      AppExecutors executors) {
    this.account = account;
    this.family = family;
    this.session = session;
    this.deviceSession = deviceSession;
    this.executors = executors;
  }

  public LiveData<MainUiState> state() {
    return state;
  }

  /** Avisos de una sola vez (p. ej. invitación aceptada); la actividad los muestra y los descarta. */
  public LiveData<@Nullable Integer> notices() {
    return notices;
  }

  public void noticeShown() {
    notices.setValue(null);
  }

  /** Código recibido por el enlace {@code saferoute://pair?code=…} para prellenar la vinculación. */
  public @Nullable String pairingCode() {
    return pairingCode;
  }

  /** Lo llama MainActivity cada vez que la sesión empieza o termina. */
  public void onSessionChanged(boolean isSignedIn) {
    if (deviceSession.session() != null) {
      state.setValue(current().at(AppScreen.CHILD_HOME));
      return;
    }
    if (current().screen() == AppScreen.CHILD_PAIRING && !isSignedIn) {
      return;
    }
    if (!isSignedIn) {
      state.setValue(new MainUiState(AppScreen.SIGN_IN, null, List.of(), false, null));
      return;
    }
    refresh();
  }

  /** Vuelve a evaluar perfil y grupos (al iniciar sesión, tras aceptar o al reintentar). */
  public void refresh() {
    state.setValue(current().busy());
    executors.io().execute(() -> {
      Outcome<Profile> profile = account.profile();
      if (profile.value() == null) {
        LoadError error = profile.error();
        if (error == LoadError.UNAUTHORIZED) {
          session.clear();
          update(now -> now.at(AppScreen.SIGN_IN));
        } else if (session.familyGroupId() != null) {
          update(now -> now.at(AppScreen.HOME)); // Sin red: Inicio con la caché.
        } else {
          update(now -> now.failed(ErrorMessages.of(profile)));
        }
        return;
      }
      Profile value = profile.value();
      if (value.needsConsent()) {
        update(now -> withProfile(now, value).at(AppScreen.CONSENT));
        return;
      }
      chooseGroup(value);
    });
  }

  /** RF-060, RF-061: acepta los alcances pendientes de la versión vigente. */
  public void acceptConsents() {
    Profile profile = current().profile();
    if (profile == null || profile.noticeVersion() == null) {
      refresh();
      return;
    }
    state.setValue(current().busy());
    executors.io().execute(() -> {
      Outcome<Profile> outcome = account.acceptConsents(profile.noticeVersion(), profile.pendingConsents());
      if (outcome.value() == null) {
        update(now -> now.failed(ErrorMessages.of(outcome)));
        return;
      }
      chooseGroup(outcome.value());
    });
  }

  /** RF-013: grupo elegido en el selector o desde Ajustes. */
  public void selectGroup(String familyGroupId) {
    session.selectGroup(familyGroupId);
    state.setValue(current().at(AppScreen.HOME));
  }

  /** Muestra el selector para cambiar de grupo. */
  public void switchGroup() {
    state.setValue(current().busy());
    executors.io().execute(() -> {
      Outcome<List<FamilyGroup>> groups = family.groups();
      update(now ->
          groups.value() == null
              ? now.failed(ErrorMessages.of(groups))
              : new MainUiState(AppScreen.GROUP_PICKER, now.profile(), groups.value(), false, null));
    });
  }

  /** «Este es el teléfono del menor»: el modo menor empieza por la vinculación (SDD §5.3). */
  public void startChildMode() {
    startChildMode(null);
  }

  /** Con el código del enlace o del QR leído por la cámara del sistema; nulo si no hay. */
  public void startChildMode(@Nullable String code) {
    pairingCode = code;
    state.setValue(current().at(AppScreen.CHILD_PAIRING));
  }

  /**
   * RF-011: acepta la invitación del enlace {@code saferoute://invitations/accept?token=…} y
   * cambia al grupo al que se unió; Inicio se vuelve a abrir con ese grupo.
   */
  public void acceptInvitation(String token) {
    state.setValue(current().busy());
    executors.io().execute(() -> {
      Outcome<FamilyGroup> outcome = family.accept(token);
      FamilyGroup group = outcome.value();
      if (group == null) {
        update(now -> now.at(now.screen()));
        executors.main().execute(() -> notices.setValue(ErrorMessages.of(outcome)));
        return;
      }
      session.selectGroup(group.familyGroupId());
      update(now -> now.at(AppScreen.LOADING));
      update(now -> now.at(AppScreen.HOME));
      executors.main().execute(() -> notices.setValue(R.string.invitation_accepted));
    });
  }

  public void cancelChildMode() {
    state.setValue(current().at(AppScreen.SIGN_IN));
  }

  /** El teléfono se vinculó o se desvinculó (el servidor rechazó su token). */
  public void onDevicePairedChanged(boolean isPaired) {
    if (isPaired) {
      state.setValue(current().at(AppScreen.CHILD_HOME));
    } else if (current().screen() == AppScreen.CHILD_HOME) {
      state.setValue(current().at(AppScreen.SIGN_IN));
    }
  }

  public void signOut() {
    executors.io().execute(account::logout);
  }

  private void chooseGroup(Profile profile) {
    Outcome<List<FamilyGroup>> outcome = family.groups();
    List<FamilyGroup> groups = outcome.value();
    if (groups == null) {
      if (session.familyGroupId() != null) {
        update(now -> withProfile(now, profile).at(AppScreen.HOME));
      } else {
        update(now -> withProfile(now, profile).failed(ErrorMessages.of(outcome)));
      }
      return;
    }
    String selected = session.familyGroupId();
    boolean isSelectedValid =
        selected != null && groups.stream().anyMatch(g -> g.familyGroupId().equals(selected));
    if (isSelectedValid) {
      update(now -> withGroups(withProfile(now, profile), groups).at(AppScreen.HOME));
    } else if (groups.size() == 1) {
      session.selectGroup(groups.get(0).familyGroupId());
      update(now -> withGroups(withProfile(now, profile), groups).at(AppScreen.HOME));
    } else {
      session.selectGroup(null);
      update(now -> {
        MainUiState next = withGroups(withProfile(now, profile), groups).at(AppScreen.GROUP_PICKER);
        return groups.isEmpty() ? next.failed(R.string.family_no_groups) : next;
      });
    }
  }

  private static MainUiState withProfile(MainUiState state, Profile profile) {
    return new MainUiState(state.screen(), profile, state.groups(), state.isBusy(), state.error());
  }

  private static MainUiState withGroups(MainUiState state, List<FamilyGroup> groups) {
    return new MainUiState(state.screen(), state.profile(), List.copyOf(groups), state.isBusy(), state.error());
  }

  private void update(UnaryOperator<MainUiState> change) {
    executors.main().execute(() -> state.setValue(change.apply(current())));
  }

  private MainUiState current() {
    MainUiState value = state.getValue();
    return value == null ? MainUiState.INITIAL : value;
  }
}
