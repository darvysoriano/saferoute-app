package mx.saferoute.infrastructure.identity;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.BadJOSEException;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.net.MalformedURLException;
import java.net.URI;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.Set;
import mx.saferoute.application.port.GoogleIdentity;
import mx.saferoute.application.port.GoogleIdentityVerifier;
import org.jspecify.annotations.Nullable;

/**
 * Verifica ID tokens de Google con Nimbus (SDD §4.8): firma RS256 con las claves públicas de
 * Google, emisor, audiencia igual al client ID de SafeRoute, vencimiento y emisión, con 60 s de
 * tolerancia. Las comprobaciones de tiempo usan el reloj inyectado, no el del sistema.
 */
public final class NimbusGoogleIdentityVerifier implements GoogleIdentityVerifier {

  public static final String GOOGLE_JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs";
  private static final Set<String> ISSUERS =
      Set.of("accounts.google.com", "https://accounts.google.com");
  private static final Duration CLOCK_SKEW = Duration.ofSeconds(60);

  private final DefaultJWTProcessor<SecurityContext> processor;
  private final @Nullable String clientId;
  private final Clock clock;

  public NimbusGoogleIdentityVerifier(
      JWKSource<SecurityContext> keySource, @Nullable String clientId, Clock clock) {
    this.clientId = clientId == null || clientId.isBlank() ? null : clientId;
    this.clock = clock;
    this.processor = new DefaultJWTProcessor<>();
    processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keySource));
    // Las comprobaciones de claims se hacen abajo con el reloj inyectado.
    processor.setJWTClaimsSetVerifier((claims, context) -> {});
  }

  /** Verificador contra las claves públicas de Google, con caché y reintentos de Nimbus. */
  public static NimbusGoogleIdentityVerifier forGoogle(@Nullable String clientId, Clock clock) {
    try {
      JWKSource<SecurityContext> source =
          JWKSourceBuilder.create(URI.create(GOOGLE_JWKS_URL).toURL()).retrying(true).build();
      return new NimbusGoogleIdentityVerifier(source, clientId, clock);
    } catch (MalformedURLException e) {
      throw new IllegalStateException("URL de claves de Google inválida", e);
    }
  }

  /** Sin client ID configurado no se acepta ningún token. */
  public boolean isConfigured() {
    return clientId != null;
  }

  @Override
  public Optional<GoogleIdentity> verify(String idToken) {
    if (clientId == null || idToken == null || idToken.isBlank()) {
      return Optional.empty();
    }
    try {
      JWTClaimsSet claims = processor.process(idToken, null);
      if (!areClaimsValid(claims, clock.instant())) {
        return Optional.empty();
      }
      return Optional.of(
          new GoogleIdentity(
              claims.getSubject(),
              claims.getStringClaim("email"),
              isTrue(claims.getClaim("email_verified")),
              claims.getStringClaim("name")));
    } catch (ParseException | BadJOSEException | JOSEException e) {
      return Optional.empty();
    }
  }

  private boolean areClaimsValid(JWTClaimsSet claims, Instant now) throws ParseException {
    Date expiration = claims.getExpirationTime();
    Date issuedAt = claims.getIssueTime();
    return claims.getIssuer() != null
        && ISSUERS.contains(claims.getIssuer())
        && claims.getAudience().contains(clientId)
        && claims.getSubject() != null
        && claims.getStringClaim("email") != null
        && expiration != null
        && expiration.toInstant().plus(CLOCK_SKEW).isAfter(now)
        && (issuedAt == null || !issuedAt.toInstant().minus(CLOCK_SKEW).isAfter(now));
  }

  private static boolean isTrue(@Nullable Object value) {
    return Boolean.TRUE.equals(value) || "true".equals(value);
  }
}
