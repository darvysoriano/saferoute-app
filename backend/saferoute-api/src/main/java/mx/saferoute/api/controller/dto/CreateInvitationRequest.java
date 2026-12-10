package mx.saferoute.api.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** El correo es opcional e informativo: la invitación la acepta quien tenga el enlace. */
public record CreateInvitationRequest(
    @Email(message = "Correo inválido") @Size(max = 254, message = "Correo demasiado largo")
        @Nullable String email) {}
