package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import mx.saferoute.api.controller.dto.MeRequests;
import mx.saferoute.api.controller.dto.PreferencesResponse;
import mx.saferoute.api.controller.dto.ProfileResponse;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.service.AccountService;
import mx.saferoute.application.service.PreferenceService;
import mx.saferoute.application.service.ProfileService;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.error.SemanticException;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.ConsentScope;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Perfil, consentimientos, preferencias y eliminación de la cuenta del tutor (SDD §7.3, §7.9;
 * RF-006, RF-053, RF-054, RF-060, RF-061).
 */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "me", description = "Perfil, consentimientos y preferencias del tutor")
public class MeController {

  /** Claim con el último inicio de sesión con credenciales (JwtTokenService). */
  static final String AUTH_TIME_CLAIM = "auth_time";

  private final ProfileService profileService;
  private final PreferenceService preferenceService;
  private final AccountService accountService;

  public MeController(
      ProfileService profileService,
      PreferenceService preferenceService,
      AccountService accountService) {
    this.profileService = profileService;
    this.preferenceService = preferenceService;
    this.accountService = accountService;
  }

  @GetMapping
  @Operation(operationId = "getProfile", summary = "Get the guardian's profile and consents")
  public ProfileResponse profile(@AuthenticationPrincipal Jwt jwt) {
    return ProfileResponse.from(profileService.profile(CurrentGuardian.of(jwt)).orElseThrow());
  }

  @PatchMapping
  @Operation(
      operationId = "updateProfile",
      summary = "Update display name or phone number",
      description = "Errores: VAL-001.")
  public ProfileResponse updateProfile(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MeRequests.UpdateProfile request) {
    return ProfileResponse.from(
        profileService
            .updateProfile(CurrentGuardian.of(jwt), request.displayName(), request.phoneNumber())
            .orElseThrow());
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  @Operation(
      operationId = "deleteAccount",
      summary = "Request account deletion",
      description =
          "Exige iniciar sesión con credenciales en los últimos 5 minutos (RF-006). Los datos se"
              + " borran en ≤ 30 días (RF-063). Errores: AUT-007.")
  public void deleteAccount(@AuthenticationPrincipal Jwt jwt) {
    Instant authenticatedAt = jwt.getClaimAsInstant(AUTH_TIME_CLAIM);
    accountService
        .requestAccountDeletion(
            CurrentGuardian.of(jwt), authenticatedAt == null ? Instant.EPOCH : authenticatedAt)
        .orElseThrow();
  }

  @PostMapping("/consents")
  @Operation(
      operationId = "grantConsents",
      summary = "Accept the current privacy notice for the given scopes",
      description =
          "scopes: terms, child_location (RF-060). Una versión distinta de la vigente responde"
              + " PRV-001 (RF-061). Errores: VAL-001, PRV-001.")
  public ProfileResponse grantConsents(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MeRequests.Consents request) {
    Set<ConsentScope> scopes = EnumSet.noneOf(ConsentScope.class);
    for (String scope : request.scopes()) {
      scopes.add(parse(ConsentScope.class, scope, "Consentimiento desconocido"));
    }
    return ProfileResponse.from(
        profileService
            .grantConsents(CurrentGuardian.of(jwt), request.privacyNoticeVersion(), scopes)
            .orElseThrow());
  }

  @GetMapping("/notification-preferences")
  @Operation(
      operationId = "getNotificationPreferences",
      summary = "Get the effective notification preferences",
      description =
          "Una preferencia global por tipo y las propias de cada destino (RF-053, RF-054).")
  public PreferencesResponse preferences(@AuthenticationPrincipal Jwt jwt) {
    return PreferencesResponse.from(preferenceService.preferences(CurrentGuardian.of(jwt)));
  }

  @PutMapping("/notification-preferences")
  @Operation(
      operationId = "updateNotificationPreferences",
      summary = "Enable, disable or prioritize notification types",
      description =
          "Cada elemento crea o reemplaza la preferencia de (destino, tipo). Errores: VAL-001,"
              + " DST-001 (destino ajeno).")
  public PreferencesResponse updatePreferences(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MeRequests.Preferences request) {
    List<PreferenceService.PreferenceChange> changes =
        request.preferences().stream()
            .map(item ->
                new PreferenceService.PreferenceChange(
                    item.destinationId() == null ? null : new DestinationId(item.destinationId()),
                    parse(SafetyEventType.class, item.eventType(), "Tipo de aviso desconocido"),
                    item.isEnabled(),
                    item.isPriority()))
            .toList();
    return PreferencesResponse.from(
        preferenceService.update(CurrentGuardian.of(jwt), changes).orElseThrow());
  }

  private static <E extends Enum<E>> E parse(Class<E> type, String value, String message) {
    try {
      return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new SemanticException(Errors.Validation.INVALID_INPUT.withDescription(message));
    }
  }
}
