package mx.saferoute.api.security;

import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import mx.saferoute.infrastructure.config.SafeRouteSecurityProperties;
import mx.saferoute.infrastructure.identity.JwtTokenService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Seguridad del API (SDD §4.8): sin estado, con JWT ES256 propios validados como resource server.
 * Las rutas /api/v1/device/** exigen el alcance {@code device}, salvo la vinculación, que es
 * pública; el resto de /api/v1, el alcance {@code guardian}. Las políticas por recurso
 * (GuardianOfFamily, FamilyOwner) las aplica el servicio de aplicación. Los endpoints expuestos de
 * actuator se permiten porque el proxy inverso bloquea /actuator/* hacia internet. Las fallas de
 * autenticación se responden como problem+json mediante el manejador global de errores.
 */
@Configuration
public class SecurityConfiguration {

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver)
      throws Exception {
    AuthenticationEntryPoint entryPoint =
        (request, response, ex) -> exceptionResolver.resolveException(request, response, null, ex);
    AccessDeniedHandler accessDenied =
        (request, response, ex) -> exceptionResolver.resolveException(request, response, null, ex);
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .httpBasic(basic -> basic.disable())
        .formLogin(form -> form.disable())
        .exceptionHandling(exceptions ->
            exceptions.authenticationEntryPoint(entryPoint).accessDeniedHandler(accessDenied))
        .oauth2ResourceServer(resourceServer ->
            resourceServer
                .jwt(Customizer.withDefaults())
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(accessDenied))
        .authorizeHttpRequests(requests ->
            requests
                .requestMatchers(
                    "/actuator/health",
                    "/actuator/health/**",
                    "/actuator/info",
                    "/actuator/prometheus",
                    // Solo responden cuando springdoc está habilitado (dev y qa).
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html")
                .permitAll()
                // Cuenta del tutor: públicas salvo el reenvío de la verificación (ETS §3.2).
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/register",
                    "/api/v1/auth/login",
                    "/api/v1/auth/google",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/logout",
                    "/api/v1/auth/email/verify",
                    "/api/v1/auth/password/forgot",
                    "/api/v1/auth/password/reset")
                .permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/privacy/notice")
                .permitAll()
                // Vinculación del dispositivo: el código de vinculación es la credencial (RF-015).
                .requestMatchers(
                    HttpMethod.POST, "/api/v1/device/pair", "/api/v1/device/token/refresh")
                .permitAll()
                .requestMatchers("/api/v1/device/**")
                .hasAuthority("SCOPE_device")
                .requestMatchers("/api/v1/**")
                .hasAuthority("SCOPE_guardian")
                .anyRequest()
                .authenticated())
        .build();
  }

  /** Valida firma ES256 con la clave pública propia, emisor y vigencia. */
  @Bean
  JwtDecoder jwtDecoder(JwtTokenService tokenService, SafeRouteSecurityProperties properties) {
    NimbusJwtDecoder decoder =
        NimbusJwtDecoder.withJwkSource(new ImmutableJWKSet<>(tokenService.publicJwkSet()))
            .jwsAlgorithm(SignatureAlgorithm.ES256)
            .build();
    decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.jwtIssuer()));
    return decoder;
  }
}
