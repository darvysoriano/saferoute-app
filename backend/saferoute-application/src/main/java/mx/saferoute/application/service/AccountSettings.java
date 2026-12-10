package mx.saferoute.application.service;

import java.time.Duration;
import java.util.Objects;

/**
 * Parámetros de la cuenta (SDD §4.8).
 *
 * @param accessTokenTtl vigencia del token de acceso (15 min, RNF-SEG-03)
 * @param refreshTokenTtl vigencia del token de refresco del tutor (30 días, renovada al rotar)
 * @param emailVerificationTtl vigencia del enlace de verificación (24 h, CU-01 5a)
 * @param passwordResetTtl vigencia del enlace de recuperación (60 min, RF-004)
 * @param reauthenticationWindow antigüedad máxima del inicio de sesión para eliminar la cuenta (5
 *     min)
 * @param defaultFamilyName nombre del grupo creado en el registro
 */
public record AccountSettings(
    Duration accessTokenTtl,
    Duration refreshTokenTtl,
    Duration emailVerificationTtl,
    Duration passwordResetTtl,
    Duration reauthenticationWindow,
    String defaultFamilyName) {

  public AccountSettings {
    Objects.requireNonNull(accessTokenTtl, "accessTokenTtl");
    Objects.requireNonNull(refreshTokenTtl, "refreshTokenTtl");
    Objects.requireNonNull(emailVerificationTtl, "emailVerificationTtl");
    Objects.requireNonNull(passwordResetTtl, "passwordResetTtl");
    Objects.requireNonNull(reauthenticationWindow, "reauthenticationWindow");
    Objects.requireNonNull(defaultFamilyName, "defaultFamilyName");
  }

  public static AccountSettings defaults() {
    return new AccountSettings(
        Duration.ofMinutes(15),
        Duration.ofDays(30),
        Duration.ofHours(24),
        Duration.ofMinutes(60),
        Duration.ofMinutes(5),
        "Mi familia");
  }
}
