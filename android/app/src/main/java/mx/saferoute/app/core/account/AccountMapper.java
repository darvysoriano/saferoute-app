package mx.saferoute.app.core.account;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.account.AccountDtos.AuthResponse;
import mx.saferoute.app.core.account.AccountDtos.NoticeDto;
import mx.saferoute.app.core.account.AccountDtos.PreferenceDto;
import mx.saferoute.app.core.account.AccountDtos.ProfileDto;
import mx.saferoute.app.core.account.AccountDtos.TokensDto;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.TokenRefresher;
import org.jspecify.annotations.Nullable;

/** Conversión de las respuestas de la cuenta; una respuesta incompleta devuelve nulo. */
public final class AccountMapper {

  private AccountMapper() {}

  public static @Nullable Session session(AuthResponse response) {
    if (response.guardian == null || response.guardian.guardianId == null) {
      return null;
    }
    TokenRefresher.Tokens tokens = tokens(response.tokens);
    if (tokens == null) {
      return null;
    }
    return new Session(
        response.guardian.guardianId,
        valueOr(response.guardian.displayName, ""),
        valueOr(response.guardian.email, ""),
        tokens.accessToken(),
        tokens.accessTokenExpiresAt(),
        tokens.refreshToken(),
        response.familyGroupId);
  }

  public static TokenRefresher.@Nullable Tokens tokens(@Nullable TokensDto dto) {
    if (dto == null
        || dto.accessToken == null
        || dto.refreshToken == null
        || dto.accessTokenExpiresAt == null) {
      return null;
    }
    try {
      return new TokenRefresher.Tokens(
          dto.accessToken, Instant.parse(dto.accessTokenExpiresAt), dto.refreshToken);
    } catch (DateTimeParseException e) {
      return null;
    }
  }

  public static @Nullable Profile profile(ProfileDto dto) {
    if (dto.guardianId == null) {
      return null;
    }
    return new Profile(
        dto.guardianId,
        valueOr(dto.email, ""),
        valueOr(dto.displayName, ""),
        dto.isEmailVerified,
        dto.currentPrivacyNoticeVersion,
        dto.pendingConsents == null ? List.of() : List.copyOf(dto.pendingConsents));
  }

  public static @Nullable PrivacyNotice notice(NoticeDto dto) {
    return dto.version == null || dto.url == null ? null : new PrivacyNotice(dto.version, dto.url);
  }

  public static List<Preference> preferences(@Nullable List<PreferenceDto> dtos) {
    List<Preference> result = new ArrayList<>();
    if (dtos != null) {
      for (PreferenceDto dto : dtos) {
        if (dto.eventType != null) {
          result.add(
              new Preference(
                  dto.destinationId, dto.eventType, dto.isEnabled, dto.isPriority, dto.isDefault));
        }
      }
    }
    return List.copyOf(result);
  }

  public static PreferenceDto dto(Preference preference) {
    PreferenceDto dto = new PreferenceDto();
    dto.destinationId = preference.destinationId();
    dto.eventType = preference.eventType();
    dto.isEnabled = preference.isEnabled();
    dto.isPriority = preference.isPriority();
    return dto;
  }

  private static String valueOr(@Nullable String value, String fallback) {
    return value == null ? fallback : value;
  }
}
