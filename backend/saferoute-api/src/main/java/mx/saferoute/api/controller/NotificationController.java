package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import mx.saferoute.api.controller.dto.InboxResponse;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.service.NotificationService;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.error.SemanticException;
import mx.saferoute.domain.model.notification.NotificationId;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Bandeja de avisos y tokens FCM del tutor (SDD §7.3, §10.4, §10.5; RF-038, RF-039). */
@RestController
@RequestMapping("/api/v1/me")
@Tag(
    name = "notifications",
    description = "Bandeja de avisos y tokens FCM del tutor (RF-038 a RF-042)")
public class NotificationController {

  private final NotificationService notificationService;

  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @GetMapping("/notifications")
  @Operation(
      operationId = "listNotifications",
      summary = "List the guardian's notification inbox",
      description =
          "De la más reciente a la más antigua, con cursor. Incluye los avisos desactivados"
              + " (status skipped): la bandeja es la fuente de verdad. Errores: VAL-001.")
  public InboxResponse inbox(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "50") int limit,
      @RequestParam(required = false) @Nullable String cursor) {
    return InboxResponse.from(
        notificationService
            .inbox(CurrentGuardian.of(jwt), cursor == null ? null : notificationId(cursor), limit)
            .orElseThrow());
  }

  @PostMapping("/notifications/{notificationId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "markNotificationRead",
      summary = "Mark a notification as read",
      description = "Responde 204. Errores: NTF-002 (inexistente o de otro tutor).")
  public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID notificationId) {
    notificationService
        .markRead(CurrentGuardian.of(jwt), new NotificationId(notificationId))
        .orElseThrow();
  }

  @PutMapping("/push-tokens/{token}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "registerPushToken",
      summary = "Register or refresh the FCM token of this phone",
      description =
          "Al iniciar sesión, al arrancar y en onNewToken (SDD §10.5). Idempotente; un token de"
              + " otro tutor pasa a este. Responde 204. Errores: NTF-001.")
  public void registerPushToken(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
    notificationService.registerPushToken(CurrentGuardian.of(jwt), token).orElseThrow();
  }

  @DeleteMapping("/push-tokens/{token}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "unregisterPushToken",
      summary = "Remove the FCM token of this phone",
      description = "Al cerrar sesión. Responde 204. Errores: NTF-001.")
  public void unregisterPushToken(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
    notificationService.unregisterPushToken(CurrentGuardian.of(jwt), token).orElseThrow();
  }

  private static NotificationId notificationId(String cursor) {
    try {
      return new NotificationId(UUID.fromString(cursor));
    } catch (IllegalArgumentException e) {
      throw new SemanticException(
          Errors.Validation.INVALID_INPUT.withDescription("Cursor inválido"));
    }
  }
}
