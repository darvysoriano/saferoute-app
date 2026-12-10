package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.RefreshToken;
import mx.saferoute.application.port.RefreshTokenStore;
import mx.saferoute.infrastructure.persistence.entity.RefreshTokenEntity;

/** Tokens de refresco sobre la tabla refresh_token. */
public final class JpaRefreshTokenStore implements RefreshTokenStore {

  private final EntityManager entityManager;

  public JpaRefreshTokenStore(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public void save(RefreshToken token) {
    RefreshTokenEntity entity = new RefreshTokenEntity();
    entity.setRefreshTokenId(token.refreshTokenId());
    entity.setPrincipalType(dbValue(token.principalType()));
    entity.setPrincipalId(token.principalId());
    entity.setTokenHash(token.tokenHash());
    entity.setFamilyId(token.familyId());
    entity.setAuthenticatedAt(token.authenticatedAt());
    entity.setExpiresAt(token.expiresAt());
    entity.setRevokedAt(token.revokedAt());
    entity.setReplacedByTokenId(token.replacedByTokenId());
    entityManager.persist(entity);
    // Los tokens se crean y se marcan como reemplazados en la misma transacción: la fila nueva debe
    // existir antes de que otra la referencie en replaced_by_token_id.
    entityManager.flush();
  }

  @Override
  public Optional<RefreshToken> findByHash(String tokenHash) {
    return entityManager
        .createQuery(
            "SELECT t FROM RefreshTokenEntity t WHERE t.tokenHash = :hash",
            RefreshTokenEntity.class)
        .setParameter("hash", tokenHash)
        .getResultList()
        .stream()
        .findFirst()
        .map(t ->
            new RefreshToken(
                t.getRefreshTokenId(),
                PrincipalType.valueOf(t.getPrincipalType().toUpperCase(Locale.ROOT)),
                t.getPrincipalId(),
                t.getTokenHash(),
                t.getFamilyId(),
                t.getAuthenticatedAt(),
                t.getExpiresAt(),
                t.getRevokedAt(),
                t.getReplacedByTokenId()));
  }

  @Override
  public void markReplaced(UUID refreshTokenId, UUID replacedByTokenId, Instant at) {
    RefreshTokenEntity entity = entityManager.find(RefreshTokenEntity.class, refreshTokenId);
    if (entity != null) {
      entity.setReplacedByTokenId(replacedByTokenId);
      entity.setRevokedAt(at);
    }
  }

  @Override
  public void revokeFamily(UUID familyId, Instant at) {
    entityManager
        .createQuery(
            "UPDATE RefreshTokenEntity t SET t.revokedAt = :at WHERE t.familyId = :familyId AND t.revokedAt IS NULL")
        .setParameter("at", at)
        .setParameter("familyId", familyId)
        .executeUpdate();
  }

  @Override
  public void revokeAllForPrincipal(PrincipalType principalType, UUID principalId, Instant at) {
    entityManager
        .createQuery(
            "UPDATE RefreshTokenEntity t SET t.revokedAt = :at"
                + " WHERE t.principalType = :type AND t.principalId = :principalId AND t.revokedAt IS NULL")
        .setParameter("at", at)
        .setParameter("type", dbValue(principalType))
        .setParameter("principalId", principalId)
        .executeUpdate();
  }

  private static String dbValue(PrincipalType principalType) {
    return principalType.name().toLowerCase(Locale.ROOT);
  }
}
