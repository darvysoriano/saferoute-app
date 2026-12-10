package mx.saferoute.domain.model.family;

import java.time.Instant;
import java.util.Objects;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Pertenencia de un tutor a un grupo. Entidad del agregado FamilyGroup. */
public final class Membership {

  private final GuardianId guardianId;
  private MembershipRole role;
  private boolean isActive;
  private final Instant joinedAt;

  Membership(GuardianId guardianId, MembershipRole role, boolean isActive, Instant joinedAt) {
    this.guardianId = Objects.requireNonNull(guardianId, "guardianId");
    this.role = Objects.requireNonNull(role, "role");
    this.isActive = isActive;
    this.joinedAt = Objects.requireNonNull(joinedAt, "joinedAt");
  }

  /** Reconstruye la membresía desde persistencia. */
  public static Membership rehydrate(
      GuardianId guardianId, MembershipRole role, boolean isActive, Instant joinedAt) {
    return new Membership(guardianId, role, isActive, joinedAt);
  }

  void changeRole(MembershipRole newRole) {
    role = newRole;
  }

  void activate() {
    isActive = true;
  }

  void deactivate() {
    isActive = false;
  }

  public GuardianId guardianId() {
    return guardianId;
  }

  public MembershipRole role() {
    return role;
  }

  public boolean isActive() {
    return isActive;
  }

  public Instant joinedAt() {
    return joinedAt;
  }
}
