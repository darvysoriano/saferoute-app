package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import mx.saferoute.application.dto.AccessToken;
import mx.saferoute.application.port.PrincipalType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("RF-001")
@Tag("RF-002")
class JwtTokenServiceTest {

  private final ECKey key = JwtTokenService.generateEphemeralKey();
  private final JwtTokenService service =
      new JwtTokenService(key, "saferoute", Duration.ofMinutes(15));
  private final Instant now = Instant.parse("2026-11-09T12:00:00Z");

  @Test
  void issueAccessToken_tutor_firmaConEs256LosClaimsDelSdd() throws Exception {
    UUID guardianId = UUID.randomUUID();
    Instant authenticatedAt = now.minusSeconds(120);

    AccessToken token =
        service.issueAccessToken(PrincipalType.GUARDIAN, guardianId, authenticatedAt, now);

    SignedJWT jwt = SignedJWT.parse(token.value());
    JWTClaimsSet claims = jwt.getJWTClaimsSet();
    assertThat(jwt.getHeader().getAlgorithm()).isEqualTo(JWSAlgorithm.ES256);
    assertThat(jwt.getHeader().getKeyID()).isEqualTo(key.getKeyID());
    assertThat(jwt.verify(new ECDSAVerifier(service.publicJwkSet().getKeys().getFirst().toECKey())))
        .isTrue();
    assertThat(claims.getIssuer()).isEqualTo("saferoute");
    assertThat(claims.getSubject()).isEqualTo(guardianId.toString());
    assertThat(claims.getStringClaim(JwtTokenService.SCOPE_CLAIM)).isEqualTo("guardian");
    assertThat(claims.getLongClaim(JwtTokenService.AUTH_TIME_CLAIM))
        .isEqualTo(authenticatedAt.getEpochSecond());
    assertThat(claims.getExpirationTime().toInstant()).isEqualTo(now.plus(Duration.ofMinutes(15)));
    assertThat(token.expiresAt()).isEqualTo(now.plus(Duration.ofMinutes(15)));
    assertThat(claims.getJWTID()).isNotBlank();
  }

  @Test
  void issueAccessToken_firmaVerificadaConOtraClave_esInvalida() throws Exception {
    AccessToken token = service.issueAccessToken(PrincipalType.DEVICE, UUID.randomUUID(), now, now);
    ECKey otherKey = new ECKeyGenerator(Curve.P_256).generate();

    assertThat(SignedJWT.parse(token.value()).verify(new ECDSAVerifier(otherKey.toPublicJWK())))
        .isFalse();
  }

  @Test
  void publicJwkSet_clavesPublicadas_noIncluyenLaPartePrivada() {
    assertThat(service.publicJwkSet().getKeys())
        .singleElement()
        .satisfies(jwk -> assertThat(jwk.isPrivate()).isFalse());
  }

  @Test
  void jwtTokenService_clavePublica_esRechazada() {
    assertThatThrownBy(
            () -> new JwtTokenService(key.toPublicJWK(), "saferoute", Duration.ofMinutes(15)))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
