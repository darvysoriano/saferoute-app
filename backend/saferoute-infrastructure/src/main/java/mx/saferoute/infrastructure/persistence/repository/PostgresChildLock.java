package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.domain.model.child.ChildId;

/**
 * Bloqueo consultivo por menor, liberado al terminar la transacción (SDD §4.7): {@code
 * pg_advisory_xact_lock(hashtext(child_id))}. Exige una transacción en curso.
 */
public final class PostgresChildLock implements ChildLock {

  private final EntityManager entityManager;

  public PostgresChildLock(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public void lock(ChildId childId) {
    entityManager
        .createNativeQuery("SELECT pg_advisory_xact_lock(hashtext(CAST(:childId AS text)))")
        .setParameter("childId", childId.value().toString())
        .getSingleResult();
  }
}
