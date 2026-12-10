package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.AccountToken;
import mx.saferoute.application.port.AccountTokenPurpose;
import mx.saferoute.application.port.AccountTokenStore;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.infrastructure.persistence.entity.AccountTokenEntity;

/** Tokens de un solo uso sobre la tabla account_token. */
public final class JpaAccountTokenStore implements AccountTokenStore {

  private final EntityManager entityManager;

  public JpaAccountTokenStore(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public void save(AccountToken token) {
    AccountTokenEntity entity = new AccountTokenEntity();
    entity.setAccountTokenId(token.accountTokenId());
    entity.setGuardianId(token.guardianId().value());
    entity.setPurpose(dbValue(token.purpose()));
    entity.setTokenHash(token.tokenHash());
    entity.setExpiresAt(token.expiresAt());
    entity.setUsedAt(token.usedAt());
    entity.setIsActive(true);
    entityManager.persist(entity);
  }

  @Override
  public Optional<AccountToken> findByHash(AccountTokenPurpose purpose, String tokenHash) {
    return entityManager
        .createQuery(
            "SELECT t FROM AccountTokenEntity t"
                + " WHERE t.tokenHash = :hash AND t.purpose = :purpose AND t.isActive = true",
            AccountTokenEntity.class)
        .setParameter("hash", tokenHash)
        .setParameter("purpose", dbValue(purpose))
        .getResultList()
        .stream()
        .findFirst()
        .map(t ->
            new AccountToken(
                t.getAccountTokenId(),
                new GuardianId(t.getGuardianId()),
                purpose,
                t.getTokenHash(),
                t.getExpiresAt(),
                t.getUsedAt()));
  }

  @Override
  public void markUsed(UUID accountTokenId, Instant usedAt) {
    AccountTokenEntity entity = entityManager.find(AccountTokenEntity.class, accountTokenId);
    if (entity != null && entity.getUsedAt() == null) {
      entity.setUsedAt(usedAt);
    }
  }

  @Override
  public void invalidatePending(GuardianId guardianId, AccountTokenPurpose purpose) {
    entityManager
        .createQuery(
            "UPDATE AccountTokenEntity t SET t.isActive = false"
                + " WHERE t.guardianId = :guardianId AND t.purpose = :purpose"
                + " AND t.usedAt IS NULL AND t.isActive = true")
        .setParameter("guardianId", guardianId.value())
        .setParameter("purpose", dbValue(purpose))
        .executeUpdate();
  }

  private static String dbValue(AccountTokenPurpose purpose) {
    return purpose.name().toLowerCase(Locale.ROOT);
  }
}
