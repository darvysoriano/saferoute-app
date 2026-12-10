package mx.saferoute.api.controller.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Invitación emitida. {@code inviteUrl} es el enlace que el tutor comparte; {@code token} solo se
 * devuelve en esta respuesta.
 */
public record InvitationResponse(
    UUID invitationId, UUID familyGroupId, String token, String inviteUrl, Instant expiresAt) {}
