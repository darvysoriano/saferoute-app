package mx.saferoute.infrastructure.identity;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import mx.saferoute.application.dto.AccessToken;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.TokenService;
import mx.saferoute.domain.common.UuidV7;

/**
 * Tokens de acceso JWT firmados con ES256 (SDD §4.8). Claims: {@code iss}, {@code sub}
 * (identificador del tutor o del dispositivo), {@code scope} ({@code guardian} o {@code device}),
 * {@code iat}, {@code exp}, {@code jti} y {@code auth_time} (último inicio de sesión con
 * credenciales).
 */
public final class JwtTokenService implements TokenService {

  public static final String SCOPE_CLAIM = "scope";
  public static final String AUTH_TIME_CLAIM = "auth_time";

  private final ECKey signingKey;
  private final ECDSASigner signer;
  private final String issuer;
  private final Duration accessTokenTtl;

  public JwtTokenService(ECKey signingKey, String issuer, Duration accessTokenTtl) {
    if (!signingKey.isPrivate() || !Curve.P_256.equals(signingKey.getCurve())) {
      throw new IllegalArgumentException("La clave de firma debe ser una clave privada EC P-256");
    }
    this.signingKey = signingKey;
    this.issuer = issuer;
    this.accessTokenTtl = accessTokenTtl;
    try {
      this.signer = new ECDSASigner(signingKey);
    } catch (JOSEException e) {
      throw new IllegalArgumentException("Clave de firma inválida", e);
    }
  }

  /** Clave efímera para desarrollo y pruebas: los tokens dejan de valer al reiniciar. */
  public static ECKey generateEphemeralKey() {
    try {
      return new ECKeyGenerator(Curve.P_256).keyID(UuidV7.next().toString()).generate();
    } catch (JOSEException e) {
      throw new IllegalStateException("No se pudo generar la clave EC", e);
    }
  }

  @Override
  public AccessToken issueAccessToken(
      PrincipalType principalType, UUID principalId, Instant authenticatedAt, Instant now) {
    Instant expiresAt = now.plus(accessTokenTtl);
    JWTClaimsSet claims =
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .subject(principalId.toString())
            .claim(SCOPE_CLAIM, principalType.name().toLowerCase(Locale.ROOT))
            .claim(AUTH_TIME_CLAIM, authenticatedAt.getEpochSecond())
            .issueTime(Date.from(now))
            .expirationTime(Date.from(expiresAt))
            .jwtID(UuidV7.next().toString())
            .build();
    JWSHeader header =
        new JWSHeader.Builder(JWSAlgorithm.ES256)
            .type(JOSEObjectType.JWT)
            .keyID(signingKey.getKeyID())
            .build();
    SignedJWT jwt = new SignedJWT(header, claims);
    try {
      jwt.sign(signer);
    } catch (JOSEException e) {
      throw new IllegalStateException("No se pudo firmar el token de acceso", e);
    }
    return new AccessToken(jwt.serialize(), expiresAt);
  }

  /** Claves públicas para validar los tokens y publicar en /.well-known/jwks.json. */
  public JWKSet publicJwkSet() {
    return new JWKSet(signingKey.toPublicJWK());
  }
}
