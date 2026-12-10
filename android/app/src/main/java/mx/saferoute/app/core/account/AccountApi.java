package mx.saferoute.app.core.account;

import mx.saferoute.app.core.account.AccountDtos.AuthResponse;
import mx.saferoute.app.core.account.AccountDtos.ConsentRequest;
import mx.saferoute.app.core.account.AccountDtos.EmailRequest;
import mx.saferoute.app.core.account.AccountDtos.GoogleRequest;
import mx.saferoute.app.core.account.AccountDtos.OneTimeTokenRequest;
import mx.saferoute.app.core.account.AccountDtos.ResetPasswordRequest;
import mx.saferoute.app.core.account.AccountDtos.LoginRequest;
import mx.saferoute.app.core.account.AccountDtos.NoticeDto;
import mx.saferoute.app.core.account.AccountDtos.PreferencesDto;
import mx.saferoute.app.core.account.AccountDtos.PreferencesRequest;
import mx.saferoute.app.core.account.AccountDtos.ProfileDto;
import mx.saferoute.app.core.account.AccountDtos.RefreshRequest;
import mx.saferoute.app.core.account.AccountDtos.RegisterRequest;
import mx.saferoute.app.core.account.AccountDtos.TokensDto;
import mx.saferoute.app.core.account.AccountDtos.UpdateProfileRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;

/** Cuenta del tutor (SDD §7.2, §7.3, §7.9). */
public interface AccountApi {

  @POST("auth/login")
  Call<AuthResponse> login(@Body LoginRequest request);

  @POST("auth/register")
  Call<AuthResponse> register(@Body RegisterRequest request);

  @POST("auth/google")
  Call<AuthResponse> google(@Body GoogleRequest request);

  @POST("auth/email/verify")
  Call<Void> verifyEmail(@Body OneTimeTokenRequest request);

  @POST("auth/password/reset")
  Call<Void> resetPassword(@Body ResetPasswordRequest request);

  @POST("auth/refresh")
  Call<TokensDto> refresh(@Body RefreshRequest request);

  @POST("auth/logout")
  Call<Void> logout(@Body RefreshRequest request);

  @POST("auth/password/forgot")
  Call<Void> forgotPassword(@Body EmailRequest request);

  @POST("auth/email/resend")
  Call<Void> resendVerification();

  @GET("privacy/notice")
  Call<NoticeDto> privacyNotice();

  @GET("me")
  Call<ProfileDto> profile();

  @PATCH("me")
  Call<ProfileDto> updateProfile(@Body UpdateProfileRequest request);

  @DELETE("me")
  Call<Void> deleteAccount();

  @POST("me/consents")
  Call<ProfileDto> grantConsents(@Body ConsentRequest request);

  @GET("me/notification-preferences")
  Call<PreferencesDto> preferences();

  @PUT("me/notification-preferences")
  Call<PreferencesDto> updatePreferences(@Body PreferencesRequest request);
}
