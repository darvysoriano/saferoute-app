package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.child.BirthYear;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.child.PairingCode;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.infrastructure.persistence.entity.ChildEntity;
import mx.saferoute.infrastructure.persistence.entity.PairingCodeEntity;

/**
 * Agregado Child sobre las tablas child y pairing_code. Un menor con baja solicitada queda con
 * is_active en falso hasta que data-erasure borra sus filas, y deja de encontrarse.
 */
public final class JpaChildRepository implements ChildRepository {

  private final EntityManager entityManager;

  public JpaChildRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<Child> findById(ChildId childId) {
    return Optional.ofNullable(entityManager.find(ChildEntity.class, childId.value()))
        .filter(ChildEntity::isActive)
        .map(this::toDomain);
  }

  @Override
  public List<Child> findByFamilyGroup(FamilyGroupId familyGroupId) {
    // child_id es UUID v7: ordenar por él es ordenar por fecha de alta.
    return entityManager
        .createQuery(
            "SELECT c FROM ChildEntity c WHERE c.familyGroupId = :id AND c.isActive = true"
                + " ORDER BY c.childId",
            ChildEntity.class)
        .setParameter("id", familyGroupId.value())
        .getResultList()
        .stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  public Optional<Child> findByRedeemablePairingCodeHashForUpdate(String codeHash) {
    return entityManager
        .createQuery(
            "SELECT p FROM PairingCodeEntity p WHERE p.codeHash = :codeHash"
                + " AND p.isActive = true AND p.redeemedAt IS NULL",
            PairingCodeEntity.class)
        .setParameter("codeHash", codeHash)
        .setLockMode(LockModeType.PESSIMISTIC_WRITE)
        .getResultList()
        .stream()
        .findFirst()
        .flatMap(code -> findById(new ChildId(code.getChildId())));
  }

  @Override
  public boolean isPairingCodeHashInUse(String codeHash) {
    return !entityManager
        .createQuery(
            "SELECT p.pairingCodeId FROM PairingCodeEntity p WHERE p.codeHash = :codeHash"
                + " AND p.isActive = true AND p.redeemedAt IS NULL",
            UUID.class)
        .setParameter("codeHash", codeHash)
        .setMaxResults(1)
        .getResultList()
        .isEmpty();
  }

  @Override
  public void save(Child child) {
    ChildEntity entity = entityManager.find(ChildEntity.class, child.id().value());
    boolean isNew = entity == null;
    if (isNew) {
      entity = new ChildEntity();
      entity.setChildId(child.id().value());
      entity.setFamilyGroupId(child.familyGroupId().value());
    }
    entity.setDisplayName(child.displayName().value());
    entity.setBirthYear(child.birthYear().map(year -> (short) year.value()).orElse(null));
    entity.setPhotoUrl(child.photoUrl().orElse(null));
    entity.setIsActive(!child.isRemovalRequested());
    if (isNew) {
      entityManager.persist(entity);
    }
    for (PairingCode code : child.pairingCodes()) {
      savePairingCode(child.id(), code);
    }
  }

  private void savePairingCode(ChildId childId, PairingCode code) {
    PairingCodeEntity entity = entityManager.find(PairingCodeEntity.class, code.pairingCodeId());
    if (entity == null) {
      entity = new PairingCodeEntity();
      entity.setPairingCodeId(code.pairingCodeId());
      entity.setChildId(childId.value());
      entity.setCodeHash(code.codeHash());
      entity.setExpiresAt(code.expiresAt());
      entity.setCreatedByGuardianId(code.createdBy().map(GuardianId::value).orElse(null));
      entityManager.persist(entity);
    }
    entity.setRedeemedAt(code.redeemedAt().orElse(null));
    entity.setIsActive(code.isActive());
  }

  private Child toDomain(ChildEntity entity) {
    List<PairingCode> codes =
        entityManager
            .createQuery(
                "SELECT p FROM PairingCodeEntity p WHERE p.childId = :id", PairingCodeEntity.class)
            .setParameter("id", entity.getChildId())
            .getResultList()
            .stream()
            .map(p ->
                PairingCode.rehydrate(
                    p.getPairingCodeId(),
                    p.getCodeHash(),
                    p.getExpiresAt(),
                    p.getCreatedByGuardianId() == null
                        ? null
                        : new GuardianId(p.getCreatedByGuardianId()),
                    p.getRedeemedAt(),
                    p.isActive()))
            .toList();
    Short birthYear = entity.getBirthYear();
    return Child.rehydrate(
        new ChildId(entity.getChildId()),
        new FamilyGroupId(entity.getFamilyGroupId()),
        new DisplayName(entity.getDisplayName()),
        birthYear == null ? null : new BirthYear(birthYear),
        entity.getPhotoUrl(),
        codes);
  }
}
