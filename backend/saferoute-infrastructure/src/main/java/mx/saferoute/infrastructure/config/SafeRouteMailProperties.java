package mx.saferoute.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuración de los correos de la cuenta (prefijo {@code saferoute.mail}).
 *
 * @param from remitente
 * @param verificationLinkBase prefijo del enlace de verificación; el token se agrega al final
 * @param passwordResetLinkBase prefijo del enlace de recuperación
 */
@ConfigurationProperties("saferoute.mail")
public record SafeRouteMailProperties(
    @DefaultValue("SafeRoute <no-reply@saferoute.local>") String from,
    @DefaultValue("saferoute://auth/verify-email?token=") String verificationLinkBase,
    @DefaultValue("saferoute://auth/reset-password?token=") String passwordResetLinkBase) {}
