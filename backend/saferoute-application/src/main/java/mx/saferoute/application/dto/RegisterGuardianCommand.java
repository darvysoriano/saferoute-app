package mx.saferoute.application.dto;

import org.jspecify.annotations.Nullable;

/** Registro con correo y contraseña (RF-001, ETS §3.2.1). */
public record RegisterGuardianCommand(
    String email,
    String password,
    String displayName,
    @Nullable String phoneNumber,
    String acceptedPrivacyNoticeVersion) {}
