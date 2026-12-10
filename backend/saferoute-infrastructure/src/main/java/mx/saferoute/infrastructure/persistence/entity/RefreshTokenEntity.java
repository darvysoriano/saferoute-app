package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Fila de la tabla refresh_token. */
@Entity
@Table(name = "refresh_token")
public class RefreshTokenEntity {

  @Id
  @Column(name = "refresh_token_id", nullable = false, updatable = false)
  private UUID refreshTokenId;

  @Column(name = "principal_type", nullable = false, updatable = false)
  private String principalType;

  @Column(name = "principal_id", nullable = false, updatable = false)
  private UUID principalId;

  @Column(name = "token_hash", nullable = false, updatable = false)
  private String tokenHash;

  @Column(name = "family_id", nullable = false, updatable = false)
  private UUID familyId;

  @Column(name = "authenticated_at", nullable = false, updatable = false)
  private Instant authenticatedAt;

  @Column(name = "expires_at")
  private @Nullable Instant expiresAt;

  @Column(name = "revoked_at")
  private @Nullable Instant revokedAt;

  @Column(name = "replaced_by_token_id")
  private @Nullable UUID replacedByTokenId;

  public UUID getRefreshTokenId() {
    return refreshTokenId;
  }

  public void setRefreshTokenId(UUID refreshTokenId) {
    this.refreshTokenId = refreshTokenId;
  }

  public String getPrincipalType() {
    return principalType;
  }

  public void setPrincipalType(String principalType) {
    this.principalType = principalType;
  }

  public UUID getPrincipalId() {
    return principalId;
  }

  public void setPrincipalId(UUID principalId) {
    this.principalId = principalId;
  }

  public String getTokenHash() {
    return tokenHash;
  }

  public void setTokenHash(String tokenHash) {
    this.tokenHash = tokenHash;
  }

  public UUID getFamilyId() {
    return familyId;
  }

  public void setFamilyId(UUID familyId) {
    this.familyId = familyId;
  }

  public Instant getAuthenticatedAt() {
    return authenticatedAt;
  }

  public void setAuthenticatedAt(Instant authenticatedAt) {
    this.authenticatedAt = authenticatedAt;
  }

  public @Nullable Instant getExpiresAt() {
    return expiresAt;
  }

  public void setExpiresAt(@Nullable Instant expiresAt) {
    this.expiresAt = expiresAt;
  }

  public @Nullable Instant getRevokedAt() {
    return revokedAt;
  }

  public void setRevokedAt(@Nullable Instant revokedAt) {
    this.revokedAt = revokedAt;
  }

  public @Nullable UUID getReplacedByTokenId() {
    return replacedByTokenId;
  }

  public void setReplacedByTokenId(@Nullable UUID replacedByTokenId) {
    this.replacedByTokenId = replacedByTokenId;
  }
}
