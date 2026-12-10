package mx.saferoute.domain.model.family;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FamilyGroupTest {

  private final Instant now = Instant.parse("2026-11-09T12:00:00Z");
  private final GuardianId owner = GuardianId.newId();
  private final GuardianId member = GuardianId.newId();
  private FamilyGroup group;

  @BeforeEach
  void setUp() {
    group = FamilyGroup.create(new DisplayName("Familia"), owner, now);
    group.invite(owner, "hash-1", null, now);
    group.acceptInvitation("hash-1", member, now);
    group.pullDomainEvents();
  }

  @Test
  void invite_tutorSecundario_devuelveFam003() {
    assertThat(group.invite(member, "hash-2", null, now).error().code()).isEqualTo("FAM-003");
  }

  @Test
  void acceptInvitation_vencida_devuelveFam002() {
    group.invite(owner, "hash-2", null, now);

    assertThat(
            group
                .acceptInvitation("hash-2", GuardianId.newId(), now.plus(Duration.ofDays(7)))
                .error()
                .code())
        .isEqualTo("FAM-002");
  }

  @Test
  void acceptInvitation_yaUsada_devuelveFam002() {
    assertThat(group.acceptInvitation("hash-1", GuardianId.newId(), now).error().code())
        .isEqualTo("FAM-002");
  }

  @Test
  void revoke_tutorSecundario_pierdeElAccesoYEmiteEvento() {
    group.revoke(owner, member, now);

    assertThat(group.isActiveMember(member)).isFalse();
    assertThat(group.requireMember(member).error().code()).isEqualTo("FAM-004");
    assertThat(group.pullDomainEvents()).singleElement().isInstanceOf(GuardianRevoked.class);
  }

  @Test
  void revoke_tutorPrincipal_devuelveFam005() {
    assertThat(group.revoke(owner, owner, now).error().code()).isEqualTo("FAM-005");
  }

  @Test
  void transferOwnership_aTutorActivo_cambiaElPrincipal() {
    group.transferOwnership(owner, member, now);

    assertThat(group.isOwner(member)).isTrue();
    assertThat(group.isOwner(owner)).isFalse();
    assertThat(group.memberships())
        .filteredOn(membership -> membership.role() == MembershipRole.OWNER)
        .singleElement()
        .extracting(Membership::guardianId)
        .isEqualTo(member);
  }
}
