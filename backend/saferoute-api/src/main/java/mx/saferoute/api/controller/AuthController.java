package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.saferoute.api.controller.dto.AuthRequests;
import mx.saferoute.api.controller.dto.AuthResponse;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.dto.AuthenticationResult;
import mx.saferoute.application.dto.GoogleLoginCommand;
import mx.saferoute.application.dto.RegisterGuardianCommand;
import mx.saferoute.application.service.AccountService;
import mx.saferoute.application.service.ProfileService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cuenta del tutor (SDD §7.2, ETS §3.2; RF-001 a RF-005). Todo es público salvo el reenvío de la
 * verificación. Las respuestas con tokens no se guardan en cachés (Cache-Control: no-store).
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "auth", description = "Registro, inicio de sesión y recuperación de la cuenta")
public class AuthController {

  private final AccountService accountService;
  private final ProfileService profileService;

  public AuthController(AccountService accountService, ProfileService profileService) {
    this.accountService = accountService;
    this.profileService = profileService;
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  @SecurityRequirements
  @Operation(
      operationId = "registerGuardian",
      summary = "Register a guardian with email and password",
      description =
          "Crea el grupo familiar (RF-010) y envía la verificación del correo (RF-003). Errores:"
              + " VAL-001, AUT-004, PRV-001 (versión del aviso distinta de la vigente).")
  public ResponseEntity<AuthResponse> register(@Valid @RequestBody AuthRequests.Register request) {
    AuthenticationResult result =
        accountService
            .register(
                new RegisterGuardianCommand(
                    request.email(),
                    request.password(),
                    request.displayName(),
                    request.phoneNumber(),
                    request.acceptedPrivacyNoticeVersion()))
            .orElseThrow();
    return tokens(HttpStatus.CREATED, result);
  }

  @PostMapping("/login")
  @SecurityRequirements
  @Operation(
      operationId = "loginGuardian",
      summary = "Authenticate a guardian",
      description = "Errores: VAL-001, AUT-001, AUT-005 (demasiados intentos).")
  public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequests.Login request) {
    return tokens(
        HttpStatus.OK, accountService.login(request.email(), request.password()).orElseThrow());
  }

  @PostMapping("/google")
  @SecurityRequirements
  @Operation(
      operationId = "loginWithGoogle",
      summary = "Sign in or register with a Google ID token",
      description =
          "Una cuenta nueva exige acceptedPrivacyNoticeVersion (RF-002). Errores: AUT-001, PRV-001.")
  public ResponseEntity<AuthResponse> google(@Valid @RequestBody AuthRequests.Google request) {
    return tokens(
        HttpStatus.OK,
        accountService
            .loginWithGoogle(
                new GoogleLoginCommand(request.idToken(), request.acceptedPrivacyNoticeVersion()))
            .orElseThrow());
  }

  @PostMapping("/refresh")
  @SecurityRequirements
  @Operation(
      operationId = "refreshTokens",
      summary = "Rotate the refresh token",
      description =
          "Cada token sirve una vez; reutilizarlo revoca la sesión (AUT-003). Errores: AUT-001, AUT-003.")
  public ResponseEntity<AuthResponse.Tokens> refresh(
      @Valid @RequestBody AuthRequests.Refresh request) {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(
            AuthResponse.Tokens.from(accountService.refresh(request.refreshToken()).orElseThrow()));
  }

  @PostMapping("/logout")
  @SecurityRequirements
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "logout",
      summary = "Revoke the refresh token",
      description = "Idempotente: un token desconocido también responde 204.")
  public void logout(@Valid @RequestBody AuthRequests.Refresh request) {
    accountService.logout(request.refreshToken());
  }

  @PostMapping("/email/verify")
  @SecurityRequirements
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "verifyEmail",
      summary = "Verify the guardian's email with the token sent by mail",
      description = "RF-003. Errores: AUT-006 (token inválido, usado o vencido).")
  public void verifyEmail(@Valid @RequestBody AuthRequests.OneTimeToken request) {
    accountService.verifyEmail(request.token()).orElseThrow();
  }

  @PostMapping("/email/resend")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @Operation(
      operationId = "resendEmailVerification",
      summary = "Send a new verification email",
      description = "Requiere sesión. Errores: AUT-005.")
  public void resendVerification(@AuthenticationPrincipal Jwt jwt) {
    accountService.resendEmailVerification(CurrentGuardian.of(jwt)).orElseThrow();
  }

  @PostMapping("/password/forgot")
  @SecurityRequirements
  @ResponseStatus(HttpStatus.ACCEPTED)
  @Operation(
      operationId = "forgotPassword",
      summary = "Request a password reset link",
      description = "Siempre 202, exista o no el correo, para no revelar cuentas (RF-004).")
  public void forgotPassword(@Valid @RequestBody AuthRequests.ForgotPassword request) {
    accountService.requestPasswordReset(request.email());
  }

  @PostMapping("/password/reset")
  @SecurityRequirements
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "resetPassword",
      summary = "Set a new password with the token sent by mail",
      description = "Revoca todas las sesiones (RF-004). Errores: VAL-001, AUT-006.")
  public void resetPassword(@Valid @RequestBody AuthRequests.ResetPassword request) {
    accountService.resetPassword(request.token(), request.newPassword()).orElseThrow();
  }

  private ResponseEntity<AuthResponse> tokens(HttpStatus status, AuthenticationResult result) {
    return ResponseEntity.status(status)
        .cacheControl(CacheControl.noStore())
        .body(AuthResponse.from(result, profileService.profile(result.guardianId()).orElseThrow()));
  }
}
