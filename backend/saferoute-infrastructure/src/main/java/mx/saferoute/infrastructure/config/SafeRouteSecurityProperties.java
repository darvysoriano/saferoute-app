package mx.saferoute.infrastructure.config;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuración de identidad (prefijo {@code saferoute.security}).
 *
 * @param jwtSigningKeyPath ruta a la clave privada EC P-256 en formato JWK (JSON); sin ella se usa
 *     una clave efímera, solo admisible en dev
 * @param jwtIssuer emisor de los tokens de acceso
 * @param googleClientId client ID de OAuth de Google; sin él se rechaza todo inicio con Google
 */
@ConfigurationProperties("saferoute.security")
public record SafeRouteSecurityProperties(
    @Nullable String jwtSigningKeyPath,
    @DefaultValue("saferoute") String jwtIssuer,
    @Nullable String googleClientId) {}
