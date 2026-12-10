package mx.saferoute.app.core.account;

import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.account.AccountDtos.AuthResponse;
import mx.saferoute.app.core.account.AccountDtos.ConsentRequest;
import mx.saferoute.app.core.account.AccountDtos.EmailRequest;
import mx.saferoute.app.core.account.AccountDtos.LoginRequest;
import mx.saferoute.app.core.account.AccountDtos.NoticeDto;
import mx.saferoute.app.core.account.AccountDtos.PreferenceDto;
import mx.saferoute.app.core.account.AccountDtos.PreferencesDto;
import mx.saferoute.app.core.account.AccountDtos.PreferencesRequest;
import mx.saferoute.app.core.account.AccountDtos.ProfileDto;
import mx.saferoute.app.core.account.AccountDtos.RefreshRequest;
import mx.saferoute.app.core.account.AccountDtos.RegisterRequest;
import mx.saferoute.app.core.account.AccountDtos.TokensDto;
import mx.saferoute.app.core.account.AccountDtos.UpdateProfileRequest;
import mx.saferoute.app.core.network.ApiCalls;
import org.jspecify.annotations.Nullable;

/** Fuente remota de la cuenta; aísla Retrofit para probar el repositorio sin red. */
public interface AccountRemote {

  AuthResponse login(String email, String password) throws IOException;

  AuthResponse register(String displayName, String email, String password, String noticeVersion)
      throws IOException;

  TokensDto refresh(String refreshToken) throws IOException;

  AuthResponse google(String idToken, @Nullable String noticeVersion) throws IOException;

  void verifyEmail(String token) throws IOException;

  void resetPassword(String token, String newPassword) throws IOException;

  void logout(String refreshToken) throws IOException;

  void forgotPassword(String email) throws IOException;

  void resendVerification() throws IOException;

  NoticeDto privacyNotice() throws IOException;

  ProfileDto profile() throws IOException;

  ProfileDto updateDisplayName(String displayName) throws IOException;

  void deleteAccount() throws IOException;

  ProfileDto grantConsents(String noticeVersion, List<String> scopes) throws IOException;

  PreferencesDto preferences() throws IOException;

  PreferencesDto updatePreferences(List<PreferenceDto> preferences) throws IOException;

  static AccountRemote of(AccountApi api) {
    return new AccountRemote() {
      @Override
      public AuthResponse login(String email, String password) throws IOException {
        LoginRequest request = new LoginRequest();
        request.email = email;
        request.password = password;
        return ApiCalls.execute(api.login(request));
      }

      @Override
      public AuthResponse register(
          String displayName, String email, String password, String noticeVersion)
          throws IOException {
        RegisterRequest request = new RegisterRequest();
        request.displayName = displayName;
        request.email = email;
        request.password = password;
        request.acceptedPrivacyNoticeVersion = noticeVersion;
        return ApiCalls.execute(api.register(request));
      }

      @Override
      public AuthResponse google(String idToken, @Nullable String noticeVersion)
          throws IOException {
        AccountDtos.GoogleRequest request = new AccountDtos.GoogleRequest();
        request.idToken = idToken;
        request.acceptedPrivacyNoticeVersion = noticeVersion;
        return ApiCalls.execute(api.google(request));
      }

      @Override
      public void verifyEmail(String token) throws IOException {
        AccountDtos.OneTimeTokenRequest request = new AccountDtos.OneTimeTokenRequest();
        request.token = token;
        ApiCalls.executeEmpty(api.verifyEmail(request));
      }

      @Override
      public void resetPassword(String token, String newPassword) throws IOException {
        AccountDtos.ResetPasswordRequest request = new AccountDtos.ResetPasswordRequest();
        request.token = token;
        request.newPassword = newPassword;
        ApiCalls.executeEmpty(api.resetPassword(request));
      }

      @Override
      public TokensDto refresh(String refreshToken) throws IOException {
        return ApiCalls.execute(api.refresh(refresh(refreshToken, new RefreshRequest())));
      }

      @Override
      public void logout(String refreshToken) throws IOException {
        ApiCalls.executeEmpty(api.logout(refresh(refreshToken, new RefreshRequest())));
      }

      @Override
      public void forgotPassword(String email) throws IOException {
        EmailRequest request = new EmailRequest();
        request.email = email;
        ApiCalls.executeEmpty(api.forgotPassword(request));
      }

      @Override
      public void resendVerification() throws IOException {
        ApiCalls.executeEmpty(api.resendVerification());
      }

      @Override
      public NoticeDto privacyNotice() throws IOException {
        return ApiCalls.execute(api.privacyNotice());
      }

      @Override
      public ProfileDto profile() throws IOException {
        return ApiCalls.execute(api.profile());
      }

      @Override
      public ProfileDto updateDisplayName(String displayName) throws IOException {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.displayName = displayName;
        return ApiCalls.execute(api.updateProfile(request));
      }

      @Override
      public void deleteAccount() throws IOException {
        ApiCalls.executeEmpty(api.deleteAccount());
      }

      @Override
      public ProfileDto grantConsents(String noticeVersion, List<String> scopes)
          throws IOException {
        ConsentRequest request = new ConsentRequest();
        request.privacyNoticeVersion = noticeVersion;
        request.scopes = scopes;
        return ApiCalls.execute(api.grantConsents(request));
      }

      @Override
      public PreferencesDto preferences() throws IOException {
        return ApiCalls.execute(api.preferences());
      }

      @Override
      public PreferencesDto updatePreferences(List<PreferenceDto> preferences)
          throws IOException {
        PreferencesRequest request = new PreferencesRequest();
        request.preferences = preferences;
        return ApiCalls.execute(api.updatePreferences(request));
      }

      private RefreshRequest refresh(String token, RefreshRequest request) {
        request.refreshToken = token;
        return request;
      }
    };
  }
}
