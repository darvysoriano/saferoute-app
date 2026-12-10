package mx.saferoute.app.core.account;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Cuerpos JSON de /auth, /me y /privacy (docs/api/openapi.yaml). Campos públicos para Moshi. */
public final class AccountDtos {

  private AccountDtos() {}

  public static final class LoginRequest {
    public String email = "";
    public String password = "";
  }

  public static final class RegisterRequest {
    public String email = "";
    public String password = "";
    public String displayName = "";
    public String acceptedPrivacyNoticeVersion = "";
  }

  public static final class RefreshRequest {
    public String refreshToken = "";
  }

  public static final class EmailRequest {
    public String email = "";
  }

  /** Token de un solo uso de los enlaces del correo (verificación y restablecimiento). */
  public static final class OneTimeTokenRequest {
    public String token = "";
  }

  public static final class ResetPasswordRequest {
    public String token = "";
    public String newPassword = "";
  }

  /** RF-002: ID token de Google; la versión del aviso solo se exige al crear la cuenta. */
  public static final class GoogleRequest {
    public String idToken = "";
    public @Nullable String acceptedPrivacyNoticeVersion;
  }

  public static final class AuthResponse {
    public @Nullable GuardianDto guardian;
    public @Nullable String familyGroupId;
    public boolean isNewAccount;
    public @Nullable TokensDto tokens;
  }

  public static final class GuardianDto {
    public @Nullable String guardianId;
    public @Nullable String email;
    public @Nullable String displayName;
    public boolean isEmailVerified;
  }

  public static final class TokensDto {
    public @Nullable String accessToken;
    public @Nullable String accessTokenExpiresAt;
    public @Nullable String refreshToken;
  }

  public static final class ProfileDto {
    public @Nullable String guardianId;
    public @Nullable String email;
    public @Nullable String displayName;
    public boolean isEmailVerified;
    public @Nullable String currentPrivacyNoticeVersion;
    public @Nullable List<String> pendingConsents;
  }

  public static final class NoticeDto {
    public @Nullable String version;
    public @Nullable String url;
  }

  public static final class ConsentRequest {
    public String privacyNoticeVersion = "";
    public List<String> scopes = List.of();
  }

  public static final class UpdateProfileRequest {
    public @Nullable String displayName;
  }

  public static final class PreferencesDto {
    public @Nullable List<PreferenceDto> preferences;
  }

  public static final class PreferenceDto {
    public @Nullable String destinationId;
    public @Nullable String eventType;
    public boolean isEnabled;
    public boolean isPriority;
    public boolean isDefault;
  }

  public static final class PreferencesRequest {
    public List<PreferenceDto> preferences = List.of();
  }
}
