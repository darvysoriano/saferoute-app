package mx.saferoute.app.feature.childmode.data;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import mx.saferoute.app.core.auth.TokenRefresher;
import mx.saferoute.app.core.network.ApiCalls;
import org.jspecify.annotations.Nullable;

/**
 * Renueva el token del dispositivo con POST /device/token/refresh usando el cliente sin
 * renovación (sin él, el teléfono del menor dejaría de autenticarse a los 15 minutos).
 */
public final class DeviceTokenRefresher implements TokenRefresher {

  private final ChildModeApi plainApi;
  private final Clock clock;

  public DeviceTokenRefresher(ChildModeApi plainApi, Clock clock) {
    this.plainApi = plainApi;
    this.clock = clock;
  }

  @Override
  public @Nullable Tokens refresh(String refreshToken) {
    ChildModeDtos.RefreshRequest request = new ChildModeDtos.RefreshRequest();
    request.refreshToken = refreshToken;
    try {
      ChildModeDtos.TokensDto dto = ApiCalls.execute(plainApi.refresh(request));
      if (dto.accessToken == null || dto.refreshToken == null) {
        return null;
      }
      return new Tokens(dto.accessToken, expiresAt(dto.accessTokenExpiresAt), dto.refreshToken);
    } catch (IOException e) {
      return null;
    }
  }

  private Instant expiresAt(@Nullable String value) {
    try {
      return value == null ? clock.instant() : Instant.parse(value);
    } catch (DateTimeParseException e) {
      return clock.instant();
    }
  }
}
