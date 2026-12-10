package mx.saferoute.app.core.auth;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Sesión del tutor guardada en el teléfono. */
public record Session(
    String guardianId,
    String displayName,
    String email,
    String accessToken,
    Instant accessTokenExpiresAt,
    String refreshToken,
    @Nullable String familyGroupId) {}
