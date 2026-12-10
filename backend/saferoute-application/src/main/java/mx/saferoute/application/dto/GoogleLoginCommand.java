package mx.saferoute.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * Inicio de sesión o registro con Google (RF-002). La versión del aviso solo se exige si la cuenta
 * se crea en esta operación.
 */
public record GoogleLoginCommand(String idToken, @Nullable String acceptedPrivacyNoticeVersion) {}
