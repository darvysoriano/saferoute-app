package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.family.Invitation;
import mx.saferoute.domain.model.family.InvitationId;
import mx.saferoute.domain.model.family.Membership;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.infrastructure.persistence.entity.FamilyGroupEntity;
import mx.saferoute.infrastructure.persistence.entity.FamilyMembershipEntity;
import mx.saferoute.infrastructure.persistence.entity.InvitationEntity;

/** Agregado FamilyGroup sobre las tablas family_group, family_membership e invitation. */
public final class JpaFamilyGroupRepository implements FamilyGroupRepository {

  private final EntityManager entityManager;

  public JpaFamilyGroupRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<FamilyGroup> findById(FamilyGroupId familyGroupId) {
    FamilyGroupEntity group = entityManager.find(FamilyGroupEntity.class, familyGroupId.value());
    if (group == null) {
      return Optional.empty();
    }
    List<Membership> memberships =
        memberships(familyGroupId).stream()
            .map(m ->
                Membership.rehydrate(
                    new GuardianId(m.getGuardianId()),
                    MembershipRole.valueOf(m.getRole().toUpperCase(Locale.ROOT)),
                    m.isActive(),
                    m.getCreatedAt()))
            .toList();
    List<Invitation> invitations =
        invitations(familyGroupId).stream()
            .map(i ->
                Invitation.rehydrate(
                    new InvitationId(i.getInvitationId()),
                    i.getTokenHash(),
                    i.getEmail() == null ? null : new Email(i.getEmail()),
                    i.getInvitedByGuardianId() == null
                        ? null
                        : new GuardianId(i.getInvitedByGuardianId()),
                    i.getExpiresAt(),
                    i.getAcceptedAt(),
                    i.getAcceptedByGuardianId() == null
                        ? null
                        : new GuardianId(i.getAcceptedByGuardianId())))
            .toList();
    return Optional.of(
        FamilyGroup.rehydrate(
            familyGroupId,
            new DisplayName(group.getName()),
            new GuardianId(group.getOwnerGuardianId()),
            memberships,
            invitations));
  }

  @Override
  public List<FamilyGroup> findByActiveMember(GuardianId guardianId) {
    return entityManager
        .createQuery(
            "SELECT m.familyGroupId FROM FamilyMembershipEntity m"
                + " WHERE m.guardianId = :guardianId AND m.isActive = true ORDER BY m.createdAt",
            UUID.class)
        .setParameter("guardianId", guardianId.value())
        .getResultList()
        .stream()
        .map(id -> findById(new FamilyGroupId(id)))
        .flatMap(Optional::stream)
        .toList();
  }

  @Override
  public Optional<FamilyGroup> findByInvitationTokenHash(String tokenHash) {
    return entityManager
        .createQuery(
            "SELECT i.familyGroupId FROM InvitationEntity i WHERE i.tokenHash = :tokenHash",
            UUID.class)
        .setParameter("tokenHash", tokenHash)
        .getResultList()
        .stream()
        .findFirst()
        .flatMap(id -> findById(new FamilyGroupId(id)));
  }

  @Override
  public void save(FamilyGroup familyGroup) {
    FamilyGroupEntity group = entityManager.find(FamilyGroupEntity.class, familyGroup.id().value());
    boolean isNew = group == null;
    if (isNew) {
      group = new FamilyGroupEntity();
      group.setFamilyGroupId(familyGroup.id().value());
    }
    group.setName(familyGroup.name().value());
    group.setOwnerGuardianId(familyGroup.ownerId().value());
    if (isNew) {
      entityManager.persist(group);
    }
    List<FamilyMembershipEntity> existing = memberships(familyGroup.id());
    for (Membership membership : familyGroup.memberships()) {
      FamilyMembershipEntity entity =
          existing.stream()
              .filter(m -> m.getGuardianId().equals(membership.guardianId().value()))
              .findFirst()
              .orElse(null);
      if (entity == null) {
        entity = new FamilyMembershipEntity();
        entity.setFamilyMembershipId(UuidV7.next());
        entity.setFamilyGroupId(familyGroup.id().value());
        entity.setGuardianId(membership.guardianId().value());
        entity.setCreatedAt(membership.joinedAt());
        applyMembership(entity, membership);
        entityManager.persist(entity);
      } else {
        applyMembership(entity, membership);
      }
    }
    // El índice único de tutor principal activo exige aplicar los cambios de rol antes de las
    // altas.
    entityManager.flush();
    for (Invitation invitation : familyGroup.invitations()) {
      saveInvitation(familyGroup.id(), invitation);
    }
  }

  private static void applyMembership(FamilyMembershipEntity entity, Membership membership) {
    entity.setRole(membership.role().name().toLowerCase(Locale.ROOT));
    entity.setIsActive(membership.isActive());
  }

  private void saveInvitation(FamilyGroupId familyGroupId, Invitation invitation) {
    InvitationEntity entity = entityManager.find(InvitationEntity.class, invitation.id().value());
    if (entity == null) {
      entity = new InvitationEntity();
      entity.setInvitationId(invitation.id().value());
      entity.setFamilyGroupId(familyGroupId.value());
      entity.setInvitedByGuardianId(invitation.invitedBy().map(GuardianId::value).orElse(null));
      entity.setEmail(invitation.email().map(Email::value).orElse(null));
      entity.setTokenHash(invitation.tokenHash());
      entity.setExpiresAt(invitation.expiresAt());
      entityManager.persist(entity);
    }
    entity.setAcceptedAt(invitation.acceptedAt().orElse(null));
    entity.setAcceptedByGuardianId(invitation.acceptedBy().map(GuardianId::value).orElse(null));
  }

  private List<FamilyMembershipEntity> memberships(FamilyGroupId familyGroupId) {
    return entityManager
        .createQuery(
            "SELECT m FROM FamilyMembershipEntity m WHERE m.familyGroupId = :id",
            FamilyMembershipEntity.class)
        .setParameter("id", familyGroupId.value())
        .getResultList();
  }

  private List<InvitationEntity> invitations(FamilyGroupId familyGroupId) {
    return entityManager
        .createQuery(
            "SELECT i FROM InvitationEntity i WHERE i.familyGroupId = :id", InvitationEntity.class)
        .setParameter("id", familyGroupId.value())
        .getResultList();
  }
}
