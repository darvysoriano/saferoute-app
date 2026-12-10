package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Duration;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.FamilyGroupDetail;
import mx.saferoute.application.dto.FamilyGroupSummary;
import mx.saferoute.application.dto.IssuedInvitation;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.family.GuardianInvited;
import mx.saferoute.domain.model.family.GuardianJoinedFamily;
import mx.saferoute.domain.model.family.GuardianRevoked;
import mx.saferoute.domain.model.family.Invitation;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.Guardian;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class FamilyServiceTest {

  private FamilyServiceFakes fakes;
  private FamilyService service;
  private ChildService childService;
  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;

  @BeforeEach
  void setUp() {
    fakes = FamilyServiceFakes.create();
    service = fakes.service();
    childService = fakes.childService();
    laura = fakes.guardian("Laura");
    jorge = fakes.guardian("Jorge");
    lauraGroup = fakes.groupOwnedBy(laura);
  }

  private static String code(Result<?> result) {
    return result.error().code();
  }

  /** Jorge acepta una invitación de Laura y queda como secundario. */
  private void joinJorge() {
    IssuedInvitation invitation =
        service.createInvitation(laura.id(), lauraGroup.id(), null).orElseThrow();
    service.acceptInvitation(jorge.id(), invitation.token()).orElseThrow();
  }

  private ChildView createChild(String name) {
    return childService
        .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand(name, 2016))
        .orElseThrow();
  }

  @Nested
  @Tag("RF-010")
  @Tag("RF-013")
  class Groups {

    /** ETS RF-010: tras el registro, el tutor ve su grupo como owner. */
    @Test
    void listGroups_tutorPrincipal_veSuGrupoComoOwner() {
      assertThat(service.listGroups(laura.id()))
          .singleElement()
          .satisfies(summary -> {
            assertThat(summary.familyGroupId()).isEqualTo(lauraGroup.id());
            assertThat(summary.role()).isEqualTo(MembershipRole.OWNER);
            assertThat(summary.memberCount()).isEqualTo(1);
          });
    }

    /** QA-FAM-05. */
    @Test
    void listGroups_tutorEnDosGrupos_veAmbosConSuRolEnCadaUno() {
      FamilyGroup jorgeGroup = fakes.groupOwnedBy(jorge);
      joinJorge();

      assertThat(service.listGroups(jorge.id()))
          .extracting(FamilyGroupSummary::familyGroupId, FamilyGroupSummary::role)
          .containsExactlyInAnyOrder(
              tuple(jorgeGroup.id(), MembershipRole.OWNER),
              tuple(lauraGroup.id(), MembershipRole.MEMBER));
    }

    @Test
    void getGroup_miembro_devuelveTutoresActivosYMenores() {
      joinJorge();
      createChild("Sofía");

      FamilyGroupDetail detail = service.getGroup(jorge.id(), lauraGroup.id()).orElseThrow();

      assertThat(detail.ownerGuardianId()).isEqualTo(laura.id());
      assertThat(detail.members())
          .extracting(member -> member.displayName().value())
          .containsExactlyInAnyOrder("Laura", "Jorge");
      assertThat(detail.children())
          .extracting(c -> c.displayName().value())
          .containsExactly("Sofía");
    }

    @Test
    void getGroup_tutorAjeno_respondeFam004() {
      assertThat(code(service.getGroup(jorge.id(), lauraGroup.id()))).isEqualTo("FAM-004");
    }

    @Test
    void getGroup_grupoInexistente_respondeFam001() {
      assertThat(code(service.getGroup(laura.id(), FamilyGroupId.newId()))).isEqualTo("FAM-001");
    }

    @Test
    void renameGroup_principalYSecundario_soloElPrincipalRenombra() {
      joinJorge();

      assertThat(
              service
                  .renameGroup(laura.id(), lauraGroup.id(), "  Los Pérez ")
                  .orElseThrow()
                  .name()
                  .value())
          .isEqualTo("Los Pérez");
      assertThat(code(service.renameGroup(jorge.id(), lauraGroup.id(), "Otro")))
          .isEqualTo("FAM-003");
      assertThat(code(service.renameGroup(laura.id(), lauraGroup.id(), " "))).isEqualTo("VAL-001");
    }
  }

  @Nested
  @Tag("RF-011")
  class Invitations {

    @Test
    void createInvitation_principal_emiteTokenDeSieteDiasYGuardaSoloElHash() {
      IssuedInvitation issued =
          service.createInvitation(laura.id(), lauraGroup.id(), "Abuela@Example.com").orElseThrow();

      Invitation stored =
          fakes.account.familyGroups.byId.get(lauraGroup.id()).invitations().getFirst();
      assertThat(issued.expiresAt())
          .isEqualTo(fakes.account.clock.instant().plus(Duration.ofDays(7)));
      assertThat(stored.tokenHash())
          .isEqualTo("sha:" + issued.token())
          .isNotEqualTo(issued.token());
      assertThat(stored.email())
          .hasValueSatisfying(email -> assertThat(email.value()).isEqualTo("abuela@example.com"));
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(GuardianInvited.class);
    }

    /** QA-FAM-03. */
    @Test
    void createInvitation_tutorSecundario_respondeFam003() {
      joinJorge();

      assertThat(code(service.createInvitation(jorge.id(), lauraGroup.id(), null)))
          .isEqualTo("FAM-003");
    }

    @Test
    void createInvitation_correoInvalido_respondeVal001() {
      assertThat(code(service.createInvitation(laura.id(), lauraGroup.id(), "no-es-correo")))
          .isEqualTo("VAL-001");
    }

    /** QA-FAM-01. */
    @Test
    void acceptInvitation_vigente_agregaAlTutorComoMember() {
      IssuedInvitation issued =
          service.createInvitation(laura.id(), lauraGroup.id(), null).orElseThrow();

      FamilyGroupSummary joined =
          service.acceptInvitation(jorge.id(), issued.token()).orElseThrow();

      assertThat(joined.role()).isEqualTo(MembershipRole.MEMBER);
      assertThat(joined.memberCount()).isEqualTo(2);
      assertThat(service.listGroups(jorge.id()))
          .extracting(FamilyGroupSummary::familyGroupId)
          .contains(lauraGroup.id());
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(GuardianJoinedFamily.class);
    }

    /** QA-FAM-02. */
    @Test
    void acceptInvitation_sieteDiasYUnMinutoDespues_respondeFam002() {
      IssuedInvitation issued =
          service.createInvitation(laura.id(), lauraGroup.id(), null).orElseThrow();
      fakes.account.clock.advance(Duration.ofDays(7).plusMinutes(1));

      assertThat(code(service.acceptInvitation(jorge.id(), issued.token()))).isEqualTo("FAM-002");
      assertThat(service.listGroups(jorge.id())).isEmpty();
    }

    @Test
    void acceptInvitation_yaUsadaODesconocida_respondeFam002() {
      Guardian ana = fakes.guardian("Ana");
      IssuedInvitation issued =
          service.createInvitation(laura.id(), lauraGroup.id(), null).orElseThrow();
      service.acceptInvitation(jorge.id(), issued.token()).orElseThrow();

      assertThat(code(service.acceptInvitation(ana.id(), issued.token()))).isEqualTo("FAM-002");
      assertThat(code(service.acceptInvitation(ana.id(), "token-inexistente")))
          .isEqualTo("FAM-002");
    }
  }

  @Nested
  @Tag("RF-012")
  class Revocation {

    /** QA-FAM-04: el revocado pierde el acceso en su siguiente petición. */
    @Test
    void revokeMember_principalRevocaASecundario_elRevocadoPierdeElAcceso() {
      joinJorge();
      ChildView sofia = createChild("Sofía");

      assertThat(service.revokeMember(laura.id(), lauraGroup.id(), jorge.id()).isSuccess())
          .isTrue();

      assertThat(code(childService.getChild(jorge.id(), sofia.childId()))).isEqualTo("FAM-004");
      assertThat(code(service.getGroup(jorge.id(), lauraGroup.id()))).isEqualTo("FAM-004");
      assertThat(service.listGroups(jorge.id())).isEmpty();
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(GuardianRevoked.class);
    }

    @Test
    void revokeMember_secundarioIntentaRevocar_respondeFam003() {
      joinJorge();

      assertThat(code(service.revokeMember(jorge.id(), lauraGroup.id(), laura.id())))
          .isEqualTo("FAM-003");
    }

    @Test
    void revokeMember_alTutorPrincipal_respondeFam005() {
      assertThat(code(service.revokeMember(laura.id(), lauraGroup.id(), laura.id())))
          .isEqualTo("FAM-005");
    }

    @Test
    void revokeMember_tutorQueNoEsMiembro_respondeFam004() {
      assertThat(code(service.revokeMember(laura.id(), lauraGroup.id(), jorge.id())))
          .isEqualTo("FAM-004");
    }

    @Test
    void acceptInvitation_tutorRevocadoReinvitado_vuelveAQuedarActivo() {
      joinJorge();
      service.revokeMember(laura.id(), lauraGroup.id(), jorge.id()).orElseThrow();

      joinJorge();

      assertThat(service.getGroup(jorge.id(), lauraGroup.id()).isSuccess()).isTrue();
    }
  }
}
