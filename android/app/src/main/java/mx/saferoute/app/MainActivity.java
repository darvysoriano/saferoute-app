package mx.saferoute.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.google.android.material.snackbar.Snackbar;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.Objects;
import javax.inject.Inject;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.databinding.ActivityMainBinding;
import mx.saferoute.app.feature.auth.ui.AppScreen;
import mx.saferoute.app.feature.auth.ui.MainUiState;
import mx.saferoute.app.feature.auth.ui.MainViewModel;
import mx.saferoute.app.feature.childmode.data.DeviceSessionStore;
import mx.saferoute.app.feature.childmode.ui.ChildPairingFragment;
import mx.saferoute.app.feature.destinations.ui.DestinationEditorFragment;
import mx.saferoute.app.feature.events.ui.HistoryFragment;
import mx.saferoute.app.shared.ui.Navigator;
import org.jspecify.annotations.Nullable;

/**
 * Actividad única (SDD §5.3) sobre Navigation Component. MainViewModel decide la pantalla raíz
 * (inicio de sesión, consentimiento, selector de grupo, Inicio o modo menor) y aquí se abre
 * limpiando la pila; las pestañas usan NavigationUI. Los deep links ({@code saferoute://…}) se
 * guardan, se resuelven con {@link DeepLinks} y se aplican cuando el estado lo permite: Eventos e
 * invitaciones necesitan sesión.
 */
@AndroidEntryPoint
public class MainActivity extends AppCompatActivity implements Navigator {

  private static final String STATE_SCREEN = "screen";

  @Inject SessionManager session;
  @Inject DeviceSessionStore deviceSession;

  ActivityMainBinding binding;
  private MainViewModel viewModel;
  private NavController navController;
  private @Nullable AppScreen shownScreen;
  private @Nullable Uri pendingLink;
  private boolean isNotificationPermissionAsked;

  /**
   * RF-038: en Android 13+ los avisos de llegada y salida no se muestran sin POST_NOTIFICATIONS. Se
   * pide al entrar a Inicio; si el tutor lo niega, la bandeja de Eventos sigue disponible.
   */
  private final androidx.activity.result.ActivityResultLauncher<String> notificationPermission =
      registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(), granted -> {});

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    // Al recrearse (rotación, proceso restaurado) el enlace ya se aplicó.
    pendingLink = savedInstanceState == null ? linkOf(getIntent()) : null;
    if (savedInstanceState != null && savedInstanceState.getString(STATE_SCREEN) != null) {
      shownScreen = AppScreen.valueOf(savedInstanceState.getString(STATE_SCREEN));
    }
    binding = ActivityMainBinding.inflate(getLayoutInflater());
    setContentView(binding.getRoot());
    NavHostFragment host =
        (NavHostFragment)
            Objects.requireNonNull(getSupportFragmentManager().findFragmentById(R.id.fragment_container));
    navController = host.getNavController();
    // NavigationUI marca la pestaña del destino actual; la selección abre la pestaña sin apilarla.
    NavigationUI.setupWithNavController(binding.bottomNavigation, navController);
    binding.bottomNavigation.setOnItemSelectedListener(item -> {
      openTab(item.getItemId(), null);
      return true;
    });
    binding.retryButton.setOnClickListener(v -> viewModel.refresh());
    viewModel = new ViewModelProvider(this).get(MainViewModel.class);
    viewModel.state().observe(this, this::render);
    viewModel.notices().observe(this, message -> {
      if (message != null) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        viewModel.noticeShown();
      }
    });
    session.signedIn().observe(this, signedIn -> viewModel.onSessionChanged(Boolean.TRUE.equals(signedIn)));
    deviceSession.paired().observe(this, paired -> viewModel.onDevicePairedChanged(Boolean.TRUE.equals(paired)));
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    Uri link = linkOf(intent);
    if (link != null) {
      pendingLink = link;
      consumeLink(viewModel.state().getValue());
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    if (shownScreen != null) {
      outState.putString(STATE_SCREEN, shownScreen.name());
    }
  }

  private void render(MainUiState state) {
    binding.loading.setVisibility(state.screen() == AppScreen.LOADING ? View.VISIBLE : View.GONE);
    boolean isRetryable = state.screen() == AppScreen.LOADING && state.error() != null;
    binding.errorGroup.setVisibility(isRetryable ? View.VISIBLE : View.GONE);
    if (isRetryable) {
      binding.errorText.setText(state.error());
    }
    binding.bottomNavigation.setVisibility(state.screen() == AppScreen.HOME ? View.VISIBLE : View.GONE);
    if (state.screen() == AppScreen.HOME) {
      askNotificationPermission();
    }
    if (state.screen() != shownScreen) {
      shownScreen = state.screen();
      int destination = rootOf(state.screen());
      if (destination != 0) {
        Bundle args = null;
        if (state.screen() == AppScreen.CHILD_PAIRING && viewModel.pairingCode() != null) {
          args = new Bundle();
          args.putString(ChildPairingFragment.ARG_CODE, viewModel.pairingCode());
        }
        navController.navigate(
            destination, args, new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
      }
    }
    consumeLink(state);
  }

  private void askNotificationPermission() {
    if (isNotificationPermissionAsked || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
      return;
    }
    isNotificationPermissionAsked = true;
    if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
    }
  }

  private static int rootOf(AppScreen screen) {
    return switch (screen) {
      case SIGN_IN -> R.id.auth;
      case CONSENT -> R.id.consent;
      case GROUP_PICKER -> R.id.group_picker;
      case HOME -> R.id.nav_dashboard;
      case CHILD_PAIRING -> R.id.child_pairing;
      case CHILD_HOME -> R.id.child_home;
      case LOADING -> 0;
    };
  }

  /** Aplica el deep link pendiente si el estado lo permite; si no, lo conserva. */
  private void consumeLink(@Nullable MainUiState state) {
    Uri link = pendingLink;
    if (link == null || state == null || state.screen() == AppScreen.LOADING || state.isBusy()) {
      return;
    }
    String host = link.getHost() == null ? "" : link.getHost();
    switch (host) {
      case "auth" -> navigateTo(link);
      case "events" -> {
        if (state.screen() != AppScreen.HOME) {
          return; // Espera a que el tutor inicie sesión.
        }
        navigateTo(link);
      }
      case "invitations" -> {
        if (state.screen() != AppScreen.HOME) {
          return;
        }
        pendingLink = null;
        String token = link.getQueryParameter("token");
        if (token != null && !token.isBlank()) {
          viewModel.acceptInvitation(token);
        }
      }
      case "pair" -> {
        pendingLink = null;
        if (state.screen() == AppScreen.SIGN_IN || state.screen() == AppScreen.CHILD_PAIRING) {
          viewModel.startChildMode(link.getQueryParameter("code"));
        }
      }
      default -> pendingLink = null;
    }
  }

  private void navigateTo(Uri link) {
    pendingLink = null;
    DeepLinks.Target target = DeepLinks.resolve(link);
    if (target != null) {
      navController.navigate(target.destination(), target.args());
    }
  }

  private static @Nullable Uri linkOf(@Nullable Intent intent) {
    if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction()) || intent.getData() == null) {
      return null;
    }
    Uri link = intent.getData();
    return "saferoute".equals(link.getScheme()) ? link : null;
  }

  private void openTab(int destination, @Nullable Bundle args) {
    navController.navigate(
        destination,
        args,
        new NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.nav_dashboard, destination == R.id.nav_dashboard)
            .build());
  }

  @Override
  public void openHistory(@Nullable String childId) {
    Bundle args = new Bundle();
    args.putString(HistoryFragment.ARG_CHILD_ID, childId);
    openTab(R.id.nav_history, args);
  }

  @Override
  public void openDestinationEditor(@Nullable String destinationId) {
    Bundle args = new Bundle();
    args.putString(DestinationEditorFragment.ARG_DESTINATION_ID, destinationId);
    navController.navigate(R.id.destination_editor, args);
  }

  @Override
  public void openFamily() {
    navController.navigate(R.id.family);
  }

  @Override
  public void openInbox() {
    navController.navigate(R.id.inbox);
  }

  @Override
  public void switchGroup() {
    viewModel.switchGroup();
  }

  @Override
  public void back() {
    getOnBackPressedDispatcher().onBackPressed();
  }
}
