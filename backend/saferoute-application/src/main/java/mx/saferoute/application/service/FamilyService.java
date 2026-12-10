package mx.saferoute.application.service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.FamilyGroupDetail;
import mx.saferoute.application.dto.FamilyGroupSummary;
import mx.saferoute.application.dto.FamilyMemberView;
import mx.saferoute.application.dto.IssuedInvitation;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.OpaqueTokenGenerator;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.family.Invitation;
import mx.saferoute.domain.model.family.Membership;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Casos de uso del grupo familiar (RF-011 a RF-013, SDD §7.4). RF-010, la creación del grupo al
 * registrar al tutor, la resuelve {@link AccountService}; los menores, {@link ChildService}.
 *
 * <p>Cada operación aplica en el servidor las políticas GuardianOfFamily ({@code FAM-004}) y
 * FamilyOwner ({@code FAM-003}) con una consulta de pertenencia (SDD §4.8, RNF-SEG-04): un tutor
 * revocado pierde el acceso en su siguiente petición. Los eventos de dominio se publican después de
 * confirmar la transacción.
 */
public final class FamilyService {

  private final FamilyGroupRepository familyGroups;
  private final GuardianRepository guardians;
  private final ChildRepository children;
  private final OpaqueTokenGenerator opaqueTokens;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public FamilyService(
      FamilyGroupRepository familyGroups,
      GuardianRepository guardians,
      ChildRepository children,
      OpaqueTokenGenerator opaqueTokens,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.guardians = Objects.requireNonNull(guardians, "guardians");
    this.children = Objects.requireNonNull(children, "children");
    this.opaqueTokens = Objects.requireNonNull(opaqueTokens, "opaqueTokens");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  // -------------------------------------------------------------------------------------------
  // RF-013: grupos del tutor
  // -------------------------------------------------------------------------------------------

  /** Grupos en los que el tutor está activo; un tutor puede pertenecer a varios. */
  public List<FamilyGroupSummary> listGroups(GuardianId guardianId) {
    return unitOfWork.inTransaction(() ->
        familyGroups.findByActiveMember(guardianId).stream()
            .map(group -> summary(group, guardianId))
            .toList());
  }

  /** Tutores activos y menores del grupo (política GuardianOfFamily). */
  public Result<FamilyGroupDetail> getGroup(GuardianId guardianId, FamilyGroupId familyGroupId) {
    return unitOfWork.inTransaction(() -> memberGroup(guardianId, familyGroupId).map(this::detail));
  }

  /** Renombra el grupo (política FamilyOwner). */
  public Result<FamilyGroupDetail> renameGroup(
      GuardianId guardianId, FamilyGroupId familyGroupId, String newName) {
    Result<DisplayName> name = DisplayName.of(newName);
    if (name.isFailure()) {
      return Result.failure(name.error());
    }
    return unitOfWork.inTransaction(() -> {
      Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
      if (group.isFailure()) {
        return Result.failure(group.error());
      }
      Result<Void> renamed = group.orElseThrow().rename(guardianId, name.orElseThrow());
      if (renamed.isFailure()) {
        return Result.failure(renamed.error());
      }
      familyGroups.save(group.orElseThrow());
      return Result.success(detail(group.orElseThrow()));
    });
  }

  // -------------------------------------------------------------------------------------------
  // RF-011: invitación de tutores secundarios
  // -------------------------------------------------------------------------------------------

  /**
   * Emite una invitación por enlace válida 7 días. Solo el tutor principal invita. El correo es
   * opcional y solo informativo: la invitación la acepta quien tenga el enlace.
   */
  public Result<IssuedInvitation> createInvitation(
      GuardianId guardianId, FamilyGroupId familyGroupId, @Nullable String email) {
    Email invitedEmail = null;
    if (email != null && !email.isBlank()) {
      Result<Email> parsed = Email.of(email);
      if (parsed.isFailure()) {
        return Result.failure(parsed.error());
      }
      invitedEmail = parsed.orElseThrow();
    }
    Email optionalEmail = invitedEmail;
    String rawToken = opaqueTokens.generate();
    List<DomainEvent> events = new ArrayList<>();
    Result<IssuedInvitation> result =
        unitOfWork.inTransaction(() -> {
          Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
          if (group.isFailure()) {
            return Result.failure(group.error());
          }
          Result<Invitation> invitation =
              group
                  .orElseThrow()
                  .invite(guardianId, opaqueTokens.hash(rawToken), optionalEmail, clock.instant());
          if (invitation.isFailure()) {
            return Result.failure(invitation.error());
          }
          familyGroups.save(group.orElseThrow());
          events.addAll(group.orElseThrow().pullDomainEvents());
          return Result.success(
              new IssuedInvitation(
                  invitation.orElseThrow().id(),
                  familyGroupId,
                  rawToken,
                  invitation.orElseThrow().expiresAt()));
        });
    afterCommit(result, events);
    return result;
  }

  /**
   * Acepta una invitación vigente: el tutor queda como secundario del grupo. Una invitación
   * vencida, usada o desconocida responde {@code FAM-002}.
   */
  public Result<FamilyGroupSummary> acceptInvitation(GuardianId guardianId, String rawToken) {
    String tokenHash = opaqueTokens.hash(rawToken);
    List<DomainEvent> events = new ArrayList<>();
    Result<FamilyGroupSummary> result =
        unitOfWork.inTransaction(() -> {
          Optional<FamilyGroup> group = familyGroups.findByInvitationTokenHash(tokenHash);
          if (group.isEmpty()) {
            return Result.failure(Errors.Family.INVITATION_EXPIRED);
          }
          Result<Void> accepted =
              group.get().acceptInvitation(tokenHash, guardianId, clock.instant());
          if (accepted.isFailure()) {
            return Result.failure(accepted.error());
          }
          familyGroups.save(group.get());
          events.addAll(group.get().pullDomainEvents());
          return Result.success(summary(group.get(), guardianId));
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-012: revocación de tutores
  // -------------------------------------------------------------------------------------------

  /** El tutor principal revoca a un secundario; el principal no se revoca ({@code FAM-005}). */
  public Result<Void> revokeMember(
      GuardianId guardianId, FamilyGroupId familyGroupId, GuardianId memberId) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
          if (group.isFailure()) {
            return Result.failure(group.error());
          }
          Result<Void> revoked = group.orElseThrow().revoke(guardianId, memberId, clock.instant());
          if (revoked.isFailure()) {
            return revoked;
          }
          familyGroups.save(group.orElseThrow());
          events.addAll(group.orElseThrow().pullDomainEvents());
          return Result.ok();
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  /** Grupo existente ({@code FAM-001}) del que el tutor es miembro activo ({@code FAM-004}). */
  private Result<FamilyGroup> memberGroup(GuardianId guardianId, FamilyGroupId familyGroupId) {
    Optional<FamilyGroup> group = familyGroups.findById(familyGroupId);
    if (group.isEmpty()) {
      return Result.failure(Errors.Family.NOT_FOUND);
    }
    return group.get().requireMember(guardianId).map(ignored -> group.get());
  }

  private static FamilyGroupSummary summary(FamilyGroup group, GuardianId guardianId) {
    MembershipRole role =
        group.memberships().stream()
            .filter(membership -> membership.guardianId().equals(guardianId))
            .map(Membership::role)
            .findFirst()
            .orElse(MembershipRole.MEMBER);
    return new FamilyGroupSummary(
        group.id(), group.name(), role, group.ownerId(), group.activeGuardianIds().size());
  }

  private FamilyGroupDetail detail(FamilyGroup group) {
    Map<GuardianId, Guardian> byId =
        guardians.findAllById(group.activeGuardianIds()).stream()
            .collect(Collectors.toMap(Guardian::id, Function.identity()));
    List<FamilyMemberView> members =
        group.memberships().stream()
            .filter(Membership::isActive)
            .filter(membership -> byId.containsKey(membership.guardianId()))
            .map(membership ->
                new FamilyMemberView(
                    membership.guardianId(),
                    byId.get(membership.guardianId()).displayName(),
                    membership.role(),
                    membership.joinedAt()))
            .toList();
    List<ChildView> childViews =
        children.findByFamilyGroup(group.id()).stream().map(ChildService::view).toList();
    return new FamilyGroupDetail(group.id(), group.name(), group.ownerId(), members, childViews);
  }

  private void afterCommit(Result<?> result, List<DomainEvent> events) {
    if (result.isSuccess() && !events.isEmpty()) {
      eventPublisher.publish(List.copyOf(events));
    }
  }
}
