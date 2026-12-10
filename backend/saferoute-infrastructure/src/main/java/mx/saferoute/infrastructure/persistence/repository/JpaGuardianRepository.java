package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.error.SemanticException;
import mx.saferoute.domain.model.guardian.Consent;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.guardian.PhoneNumber;
import mx.saferoute.infrastructure.persistence.entity.ConsentEntity;
import mx.saferoute.infrastructure.persistence.entity.GuardianEntity;

/** Agregado Guardian sobre las tablas guardian y consent. */
public final class JpaGuardianRepository implements GuardianRepository {

  private final EntityManager entityManager;

  public JpaGuardianRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<Guardian> findById(GuardianId guardianId) {
    return Optional.ofNullable(entityManager.find(GuardianEntity.class, guardianId.value()))
        .map(this::toDomain);
  }

  @Override
  public List<Guardian> findAllById(Collection<GuardianId> guardianIds) {
    return guardianIds.stream().map(this::findById).flatMap(Optional::stream).toList();
  }

  @Override
  public Optional<Guardian> findByEmail(Email email) {
    return entityManager
        .createQuery("SELECT g FROM GuardianEntity g WHERE g.email = :email", GuardianEntity.class)
        .setParameter("email", email.value())
        .getResultList()
        .stream()
        .findFirst()
        .map(this::toDomain);
  }

  @Override
  public boolean existsByEmail(Email email) {
    return entityManager
            .createQuery("SELECT count(g) FROM GuardianEntity g WHERE g.email = :email", Long.class)
            .setParameter("email", email.value())
            .getSingleResult()
        > 0;
  }

  @Override
  public void save(Guardian guardian) {
    GuardianEntity entity = entityManager.find(GuardianEntity.class, guardian.id().value());
    boolean isNew = entity == null;
    if (isNew) {
      entity = new GuardianEntity();
      entity.setGuardianId(guardian.id().value());
      entity.setIsActive(true);
    }
    entity.setEmail(guardian.email().value());
    entity.setPasswordHash(guardian.passwordHash().orElse(null));
    entity.setDisplayName(guardian.displayName().value());
    entity.setPhoneNumber(guardian.phoneNumber().map(PhoneNumber::value).orElse(null));
    entity.setIsEmailVerified(guardian.isEmailVerified());
    entity.setDeletionRequestedAt(guardian.deletionRequestedAt().orElse(null));
    if (isNew) {
      entityManager.persist(entity);
    }
    for (Consent consent : guardian.consents()) {
      saveConsent(guardian.id(), consent);
    }
  }

  private void saveConsent(GuardianId guardianId, Consent consent) {
    ConsentEntity entity = entityManager.find(ConsentEntity.class, consent.consentId());
    if (entity == null) {
      entity = new ConsentEntity();
      entity.setConsentId(consent.consentId());
      entity.setGuardianId(guardianId.value());
      entity.setPrivacyNoticeId(privacyNoticeId(consent.privacyNoticeVersion()));
      entity.setScope(consent.scope().name().toLowerCase(Locale.ROOT));
      entity.setGrantedAt(consent.grantedAt());
      entity.setRevokedAt(consent.revokedAt());
      entityManager.persist(entity);
    } else {
      entity.setRevokedAt(consent.revokedAt());
    }
  }

  private UUID privacyNoticeId(String version) {
    return entityManager
        .createQuery(
            "SELECT p.privacyNoticeId FROM PrivacyNoticeEntity p WHERE p.version = :version",
            UUID.class)
        .setParameter("version", version)
        .getResultList()
        .stream()
        .findFirst()
        .orElseThrow(() ->
            new SemanticException(
                Errors.Unexpected.UNCLASSIFIED.withDescription(
                    "No existe la versión del aviso de privacidad " + version)));
  }

  private Guardian toDomain(GuardianEntity entity) {
    List<Consent> consents =
        entityManager
            .createQuery(
                "SELECT c, p.version FROM ConsentEntity c, PrivacyNoticeEntity p"
                    + " WHERE p.privacyNoticeId = c.privacyNoticeId AND c.guardianId = :guardianId",
                Object[].class)
            .setParameter("guardianId", entity.getGuardianId())
            .getResultList()
            .stream()
            .map(row -> {
              ConsentEntity consent = (ConsentEntity) row[0];
              return new Consent(
                  consent.getConsentId(),
                  ConsentScope.valueOf(consent.getScope().toUpperCase(Locale.ROOT)),
                  (String) row[1],
                  consent.getGrantedAt(),
                  consent.getRevokedAt());
            })
            .toList();
    String phoneNumber = entity.getPhoneNumber();
    return Guardian.rehydrate(
        new GuardianId(entity.getGuardianId()),
        new Email(entity.getEmail()),
        entity.getPasswordHash(),
        new DisplayName(entity.getDisplayName()),
        phoneNumber == null ? null : new PhoneNumber(phoneNumber),
        entity.isEmailVerified(),
        entity.getDeletionRequestedAt(),
        consents);
  }
}
