package mx.saferoute.domain.model.family;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Agregado FamilyGroup. Invariante: exactamente un tutor principal activo
 * (uq_family_membership_family_group_id_owner).
 */
public final class FamilyGroup extends AggregateRoot<FamilyGroupId> {

  private final FamilyGroupId id;
  private DisplayName name;
  private GuardianId ownerId;
  private final List<Membership> memberships;
  private final List<Invitation> invitations;

  private FamilyGroup(
      FamilyGroupId id,
      DisplayName name,
      GuardianId ownerId,
      List<Membership> memberships,
      List<Invitation> invitations) {
    this.id = Objects.requireNonNull(id, "id");
    this.name = Objects.requireNonNull(name, "name");
    this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
    this.memberships = new ArrayList<>(memberships);
    this.invitations = new ArrayList<>(invitations);
  }

  /** Crea el grupo con su tutor principal (RF-010). */
  public static FamilyGroup create(DisplayName name, GuardianId ownerId, Instant now) {
    FamilyGroup group =
        new FamilyGroup(
            FamilyGroupId.newId(),
            name,
            ownerId,
            List.of(new Membership(ownerId, MembershipRole.OWNER, true, now)),
            List.of());
    group.raise(new FamilyGroupCreated(group.id, ownerId, now));
    return group;
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static FamilyGroup rehydrate(
      FamilyGroupId id,
      DisplayName name,
      GuardianId ownerId,
      List<Membership> memberships,
      List<Invitation> invitations) {
    return new FamilyGroup(id, name, ownerId, memberships, invitations);
  }

  public boolean isActiveMember(GuardianId guardianId) {
    return findMembership(guardianId).filter(Membership::isActive).isPresent();
  }

  public boolean isOwner(GuardianId guardianId) {
    return ownerId.equals(guardianId);
  }

  /** Política GuardianOfFamily (SDD §4.8). */
  public Result<Void> requireMember(GuardianId guardianId) {
    return isActiveMember(guardianId) ? Result.ok() : Result.failure(Errors.Family.NOT_A_MEMBER);
  }

  /** Política FamilyOwner (SDD §4.8). */
  public Result<Void> requireOwner(GuardianId guardianId) {
    return isOwner(guardianId) ? Result.ok() : Result.failure(Errors.Family.OWNER_ONLY);
  }

  public Result<Void> rename(GuardianId requestedBy, DisplayName newName) {
    if (!isOwner(requestedBy)) {
      return Result.failure(Errors.Family.OWNER_ONLY);
    }
    name = Objects.requireNonNull(newName, "newName");
    return Result.ok();
  }

  /** Emite una invitación válida 7 días (RF-011). Solo el tutor principal puede invitar. */
  public Result<Invitation> invite(
      GuardianId invitedBy, String tokenHash, @Nullable Email email, Instant now) {
    if (!isOwner(invitedBy)) {
      return Result.failure(Errors.Family.OWNER_ONLY);
    }
    Invitation invitation =
        new Invitation(
            InvitationId.newId(),
            tokenHash,
            email,
            invitedBy,
            now.plus(Invitation.VALIDITY),
            null,
            null);
    invitations.add(invitation);
    raise(new GuardianInvited(id, invitation.id(), invitedBy, now));
    return Result.success(invitation);
  }

  /** Acepta una invitación vigente; un tutor revocado vuelve a quedar activo como secundario. */
  public Result<Void> acceptInvitation(String tokenHash, GuardianId guardianId, Instant now) {
    Optional<Invitation> invitation =
        invitations.stream()
            .filter(candidate -> candidate.tokenHash().equals(tokenHash))
            .filter(candidate -> candidate.isUsableAt(now))
            .findFirst();
    if (invitation.isEmpty()) {
      return Result.failure(Errors.Family.INVITATION_EXPIRED);
    }
    invitation.get().accept(guardianId, now);
    Optional<Membership> existing = findMembership(guardianId);
    if (existing.isPresent() && existing.get().isActive()) {
      return Result.ok();
    }
    existing.ifPresentOrElse(
        Membership::activate,
        () -> memberships.add(new Membership(guardianId, MembershipRole.MEMBER, true, now)));
    raise(new GuardianJoinedFamily(id, guardianId, now));
    return Result.ok();
  }

  /**
   * Revoca a un tutor secundario (RF-012). El principal no se revoca: primero transfiere el rol.
   */
  public Result<Void> revoke(GuardianId revokedBy, GuardianId guardianId, Instant now) {
    if (!isOwner(revokedBy)) {
      return Result.failure(Errors.Family.OWNER_ONLY);
    }
    if (isOwner(guardianId)) {
      return Result.failure(Errors.Family.OWNER_CANNOT_BE_REVOKED);
    }
    Optional<Membership> membership = findMembership(guardianId).filter(Membership::isActive);
    if (membership.isEmpty()) {
      return Result.failure(Errors.Family.NOT_A_MEMBER);
    }
    membership.get().deactivate();
    raise(new GuardianRevoked(id, guardianId, revokedBy, now));
    return Result.ok();
  }

  /** Transfiere el rol de tutor principal a otro tutor activo (CU-09 3a). */
  public Result<Void> transferOwnership(GuardianId currentOwner, GuardianId newOwner, Instant now) {
    if (!isOwner(currentOwner)) {
      return Result.failure(Errors.Family.OWNER_ONLY);
    }
    if (!isActiveMember(newOwner)) {
      return Result.failure(Errors.Family.NOT_A_MEMBER);
    }
    if (currentOwner.equals(newOwner)) {
      return Result.ok();
    }
    findMembership(currentOwner)
        .ifPresent(membership -> membership.changeRole(MembershipRole.MEMBER));
    findMembership(newOwner).ifPresent(membership -> membership.changeRole(MembershipRole.OWNER));
    ownerId = newOwner;
    raise(new FamilyOwnershipTransferred(id, currentOwner, newOwner, now));
    return Result.ok();
  }

  public List<GuardianId> activeGuardianIds() {
    return memberships.stream().filter(Membership::isActive).map(Membership::guardianId).toList();
  }

  private Optional<Membership> findMembership(GuardianId guardianId) {
    return memberships.stream()
        .filter(membership -> membership.guardianId().equals(guardianId))
        .findFirst();
  }

  @Override
  public FamilyGroupId id() {
    return id;
  }

  public DisplayName name() {
    return name;
  }

  public GuardianId ownerId() {
    return ownerId;
  }

  public List<Membership> memberships() {
    return List.copyOf(memberships);
  }

  public List<Invitation> invitations() {
    return List.copyOf(invitations);
  }
}
