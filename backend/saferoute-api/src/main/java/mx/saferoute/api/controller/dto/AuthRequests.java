package mx.saferoute.api.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Cuerpos de las peticiones de /auth (ETS §3.2). Las reglas de dominio se validan en el servicio.
 */
public final class AuthRequests {

  private AuthRequests() {}

  public record Register(
      @NotBlank(message = "El correo es obligatorio")
          @Email(message = "Correo inválido")
          @Size(max = 500, message = "El correo admite hasta 500 caracteres")
          String email,
      @NotBlank(message = "La contraseña es obligatoria")
          @Size(
              min = 8,
              max = 128,
              message = "Debe tener al menos 8 caracteres con letras y números")
          String password,
      @NotBlank(message = "El nombre es obligatorio")
          @Size(max = 50, message = "El nombre admite hasta 50 caracteres")
          String displayName,
      @Pattern(regexp = "^\\+[1-9]\\d{7,14}$", message = "Teléfono en formato E.164")
          @Nullable String phoneNumber,
      @NotBlank(message = "Acepta el aviso de privacidad vigente")
          String acceptedPrivacyNoticeVersion) {}

  public record Login(
      @NotBlank(message = "El correo es obligatorio") String email,
      @NotBlank(message = "La contraseña es obligatoria") String password) {}

  public record Google(
      @NotBlank(message = "Falta el token de Google") String idToken,
      @Nullable String acceptedPrivacyNoticeVersion) {}

  public record Refresh(@NotBlank(message = "Falta el token de renovación") String refreshToken) {}

  /** Token de un solo uso recibido por correo (verificación o restablecimiento). */
  public record OneTimeToken(@NotBlank(message = "Falta el token") String token) {}

  public record ForgotPassword(@NotBlank(message = "El correo es obligatorio") String email) {}

  public record ResetPassword(
      @NotBlank(message = "Falta el token") String token,
      @NotBlank(message = "La contraseña es obligatoria")
          @Size(
              min = 8,
              max = 128,
              message = "Debe tener al menos 8 caracteres con letras y números")
          String newPassword) {}
}
