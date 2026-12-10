package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.ExternalLoginRepository;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.infrastructure.persistence.entity.ExternalLoginEntity;

/** Identidades externas sobre la tabla external_login. */
public final class JpaExternalLoginRepository implements ExternalLoginRepository {

  private final EntityManager entityManager;

  public JpaExternalLoginRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<GuardianId> findGuardianId(String provider, String subject) {
    return entityManager
        .createQuery(
            "SELECT e.guardianId FROM ExternalLoginEntity e WHERE e.provider = :provider AND e.subject = :subject",
            UUID.class)
        .setParameter("provider", provider)
        .setParameter("subject", subject)
        .getResultList()
        .stream()
        .findFirst()
        .map(GuardianId::new);
  }

  @Override
  public void link(GuardianId guardianId, String provider, String subject) {
    ExternalLoginEntity entity = new ExternalLoginEntity();
    entity.setExternalLoginId(UuidV7.next());
    entity.setGuardianId(guardianId.value());
    entity.setProvider(provider);
    entity.setSubject(subject);
    entityManager.persist(entity);
  }
}
