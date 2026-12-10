package mx.saferoute.api.controller.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Cuerpos de las peticiones de /me. */
public final class MeRequests {

  private MeRequests() {}

  /** Campos omitidos se conservan; {@code phoneNumber} vacío lo elimina. */
  public record UpdateProfile(
      @Size(max = 50, message = "El nombre admite hasta 50 caracteres")
          @Nullable String displayName,
      @Nullable String phoneNumber) {}

  /** Consentimientos de la versión vigente del aviso (RF-060): terms, child_location. */
  public record Consents(
      @NotBlank(message = "Falta la versión del aviso") String privacyNoticeVersion,
      @NotEmpty(message = "Indica al menos un consentimiento") List<String> scopes) {}

  public record Preferences(
      @NotEmpty(message = "Envía al menos una preferencia")
          @Size(max = 200, message = "Máximo 200 preferencias")
          List<@Valid @NotNull Preference> preferences) {}

  /** {@code destinationId} nulo = preferencia global del tipo. */
  public record Preference(
      @Nullable UUID destinationId,
      @NotBlank(message = "Falta el tipo de aviso") String eventType,
      boolean isEnabled,
      boolean isPriority) {}
}
