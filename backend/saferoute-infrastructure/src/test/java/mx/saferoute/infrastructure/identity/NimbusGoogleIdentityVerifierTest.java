package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;
import java.util.function.UnaryOperator;
import mx.saferoute.application.port.GoogleIdentity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** El verificador se prueba con claves RSA locales en lugar de las de Google: sin red. */
@Tag("RF-002")
class NimbusGoogleIdentityVerifierTest {

  private static final String CLIENT_ID = "saferoute-test.apps.googleusercontent.com";
  private static final Instant NOW = Instant.parse("2026-11-09T12:00:00Z");
  private static RSAKey googleKey;
  private static RSAKey foreignKey;

  private final NimbusGoogleIdentityVerifier verifier =
      new NimbusGoogleIdentityVerifier(
          new ImmutableJWKSet<>(new JWKSet(googleKey.toPublicJWK())),
          CLIENT_ID,
          Clock.fixed(NOW, ZoneOffset.UTC));

  @BeforeAll
  static void generateKeys() throws Exception {
    googleKey = new RSAKeyGenerator(2048).keyID("google-key").generate();
    foreignKey = new RSAKeyGenerator(2048).keyID("google-key").generate();
  }

  private static String token(RSAKey signingKey, UnaryOperator<JWTClaimsSet.Builder> customizer)
      throws Exception {
    JWTClaimsSet.Builder claims =
        new JWTClaimsSet.Builder()
            .issuer("https://accounts.google.com")
            .audience(CLIENT_ID)
            .subject("109876543210")
            .claim("email", "jorge@example.com")
            .claim("email_verified", true)
            .claim("name", "Jorge")
            .issueTime(Date.from(NOW.minusSeconds(30)))
            .expirationTime(Date.from(NOW.plus(Duration.ofHours(1))));
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256)
                .type(JOSEObjectType.JWT)
                .keyID(signingKey.getKeyID())
                .build(),
            customizer.apply(claims).build());
    jwt.sign(new RSASSASigner(signingKey));
    return jwt.serialize();
  }

  @Test
  void verify_tokenValido_devuelveLaIdentidad() throws Exception {
    Optional<GoogleIdentity> identity = verifier.verify(token(googleKey, c -> c));

    assertThat(identity)
        .contains(new GoogleIdentity("109876543210", "jorge@example.com", true, "Jorge"));
  }

  @Test
  void verify_emisorSinEsquema_esAceptado() throws Exception {
    assertThat(verifier.verify(token(googleKey, c -> c.issuer("accounts.google.com")))).isPresent();
  }

  /** QA-AUT-05. */
  @Test
  void verify_tokenDeOtraAudiencia_esRechazado() throws Exception {
    assertThat(
            verifier.verify(
                token(googleKey, c -> c.audience("otra-app.apps.googleusercontent.com"))))
        .isEmpty();
  }

  /** QA-AUT-05. */
  @Test
  void verify_tokenVencidoMasAllaDeLaTolerancia_esRechazado() throws Exception {
    assertThat(
            verifier.verify(
                token(googleKey, c -> c.expirationTime(Date.from(NOW.minusSeconds(61))))))
        .isEmpty();
    assertThat(
            verifier.verify(
                token(googleKey, c -> c.expirationTime(Date.from(NOW.minusSeconds(30))))))
        .isPresent();
  }

  @Test
  void verify_emisorAjeno_esRechazado() throws Exception {
    assertThat(verifier.verify(token(googleKey, c -> c.issuer("https://evil.example.com"))))
        .isEmpty();
  }

  @Test
  void verify_firmadoConOtraClave_esRechazado() throws Exception {
    assertThat(verifier.verify(token(foreignKey, c -> c))).isEmpty();
  }

  @Test
  void verify_correoNoVerificado_devuelveLaIdentidadMarcada() throws Exception {
    assertThat(verifier.verify(token(googleKey, c -> c.claim("email_verified", "false"))))
        .hasValueSatisfying(identity -> assertThat(identity.isEmailVerified()).isFalse());
  }

  @Test
  void verify_textoQueNoEsJwt_esRechazado() {
    assertThat(verifier.verify("no-es-un-jwt")).isEmpty();
  }

  @Test
  void verify_sinClientIdConfigurado_rechazaTodo() throws Exception {
    NimbusGoogleIdentityVerifier unconfigured =
        new NimbusGoogleIdentityVerifier(
            new ImmutableJWKSet<>(new JWKSet(googleKey.toPublicJWK())),
            " ",
            Clock.fixed(NOW, ZoneOffset.UTC));

    assertThat(unconfigured.isConfigured()).isFalse();
    assertThat(unconfigured.verify(token(googleKey, c -> c))).isEmpty();
  }
}
