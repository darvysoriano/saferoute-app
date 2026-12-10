package mx.saferoute.api.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import mx.saferoute.application.dto.AuthenticationResult;
import mx.saferoute.application.dto.GuardianProfile;
import mx.saferoute.application.dto.TokenPair;
import org.jspecify.annotations.Nullable;

/** Respuesta de registro e inicio de sesión (ETS §3.2.1, §3.2.2). */
public record AuthResponse(
    Guardian guardian, @Nullable UUID familyGroupId, boolean isNewAccount, Tokens tokens) {

  public record Guardian(
      UUID guardianId, String email, String displayName, boolean isEmailVerified) {}

  /** Par de tokens (esquema TokenPair). */
  @Schema(name = "AuthTokens")
  public record Tokens(
      String tokenType,
      String accessToken,
      Instant accessTokenExpiresAt,
      String refreshToken,
      Instant refreshTokenExpiresAt) {

    public static Tokens from(TokenPair pair) {
      return new Tokens(
          "Bearer",
          pair.accessToken().value(),
          pair.accessToken().expiresAt(),
          pair.refreshToken(),
          pair.refreshTokenExpiresAt());
    }
  }

  public static AuthResponse from(AuthenticationResult result, GuardianProfile profile) {
    return new AuthResponse(
        new Guardian(
            profile.guardianId().value(),
            profile.email(),
            profile.displayName(),
            profile.isEmailVerified()),
        result.familyGroupId() == null ? null : result.familyGroupId().value(),
        result.isNewAccount(),
        Tokens.from(result.tokens()));
  }
}
