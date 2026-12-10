package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.util.UUID;
import mx.saferoute.application.dto.FamilyGroupSummary;
import mx.saferoute.application.dto.IssuedInvitation;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.DataErasureScheduler;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.FamilyService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.infrastructure.InfrastructureTestApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Grupo familiar con los adaptadores reales sobre PostgreSQL 18: mapeo JPA validado contra el
 * esquema, consultas de pertenencia y programación de data-erasure en la misma transacción.
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class FamilyServiceIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired FamilyService familyService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired DataErasureScheduler erasureScheduler;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;

  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;
  private FamilyGroup jorgeGroup;

  @BeforeEach
  void createFamilies() {
    jdbc.update(
        "INSERT INTO privacy_notice (version, published_at, url)"
            + " VALUES (?, '2026-10-01T00:00:00Z', 'https://example.com/aviso')"
            + " ON CONFLICT (version) DO NOTHING",
        NOTICE);
    laura = guardian("laura");
    jorge = guardian("jorge");
    lauraGroup = group(laura);
    jorgeGroup = group(jorge);
  }

  private Guardian guardian(String name) {
    Instant now = Instant.now();
    Guardian guardian =
        Guardian.registerWithPassword(
            new Email(name + "." + UUID.randomUUID() + "@example.com"),
            "hash",
            new DisplayName(name),
            now);
    guardian.verifyEmail(now);
    guardian.grantConsent(ConsentScope.TERMS, NOTICE, now);
    guardian.grantConsent(ConsentScope.CHILD_LOCATION, NOTICE, now);
    unitOfWork.inTransaction(() -> {
      guardians.save(guardian);
      return null;
    });
    return guardian;
  }

  private FamilyGroup group(Guardian owner) {
    FamilyGroup group = FamilyGroup.create(new DisplayName("Familia"), owner.id(), Instant.now());
    unitOfWork.inTransaction(() -> {
      familyGroups.save(group);
      return null;
    });
    return group;
  }

  @Test
  @Tag("RF-011")
  @Tag("RF-012")
  @Tag("RF-013")
  void invitacionYRevocacion_conPersistenciaReal_aplicanLasPoliticas() {
    IssuedInvitation invitation =
        familyService
            .createInvitation(laura.id(), lauraGroup.id(), "Abuela@Example.com")
            .orElseThrow();
    assertThat(
            jdbc.queryForObject(
                "SELECT token_hash FROM invitation WHERE invitation_id = ?",
                String.class,
                invitation.invitationId().value()))
        .hasSize(64)
        .isNotEqualTo(invitation.token());

    familyService.acceptInvitation(jorge.id(), invitation.token()).orElseThrow();

    assertThat(familyService.listGroups(jorge.id()))
        .extracting(FamilyGroupSummary::familyGroupId, FamilyGroupSummary::role)
        .containsExactly(
            tuple(jorgeGroup.id(), MembershipRole.OWNER),
            tuple(lauraGroup.id(), MembershipRole.MEMBER));
    assertThat(familyService.getGroup(jorge.id(), lauraGroup.id()).orElseThrow().members())
        .hasSize(2);
    assertThat(familyService.acceptInvitation(jorge.id(), invitation.token()).error().code())
        .isEqualTo("FAM-002");

    familyService.revokeMember(laura.id(), lauraGroup.id(), jorge.id()).orElseThrow();

    assertThat(familyService.getGroup(jorge.id(), lauraGroup.id()).error().code())
        .isEqualTo("FAM-004");
    assertThat(familyService.listGroups(jorge.id())).hasSize(1);
  }

  @Test
  @Tag("RF-014")
  void scheduleChildErasure_transaccionRevertida_noDejaLaTarea() {
    ChildId childId = ChildId.newId();

    assertThatThrownBy(() ->
            unitOfWork.inTransaction(() -> {
              erasureScheduler.scheduleChildErasure(childId, Instant.now());
              throw new IllegalStateException("fallo simulado");
            }))
        .isInstanceOf(IllegalStateException.class);

    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM scheduled_tasks WHERE task_instance = ?",
                Long.class,
                "child:" + childId.value()))
        .isZero();
  }
}
