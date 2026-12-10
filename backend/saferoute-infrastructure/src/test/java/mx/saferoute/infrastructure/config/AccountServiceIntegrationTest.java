package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import mx.saferoute.application.dto.AuthenticationResult;
import mx.saferoute.application.dto.GoogleLoginCommand;
import mx.saferoute.application.dto.RegisterGuardianCommand;
import mx.saferoute.application.dto.TokenPair;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GoogleIdentity;
import mx.saferoute.application.port.GoogleIdentityVerifier;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.service.AccountService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.infrastructure.InfrastructureTestApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Ciclo completo de la cuenta con los adaptadores reales (JPA, Argon2, JWT, tokens opacos) sobre
 * PostgreSQL 18. Solo se simulan el correo y la verificación de Google. Hibernate valida el mapeo
 * contra el esquema al arrancar (ddl-auto: validate).
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class AccountServiceIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired AccountService accountService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;
  @MockitoBean GoogleIdentityVerifier googleVerifier;

  @BeforeEach
  void publishPrivacyNotice() {
    jdbc.update(
        "INSERT INTO privacy_notice (version, published_at, url) VALUES (?, '2026-10-01T00:00:00Z', 'https://example.com/aviso')"
            + " ON CONFLICT (version) DO NOTHING",
        NOTICE);
  }

  private String lastMailedToken(boolean isVerification) {
    ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
    if (isVerification) {
      verify(mailer, org.mockito.Mockito.atLeastOnce())
          .sendEmailVerification(
              any(Email.class), any(DisplayName.class), token.capture(), any(Instant.class));
    } else {
      verify(mailer, org.mockito.Mockito.atLeastOnce())
          .sendPasswordReset(
              any(Email.class), any(DisplayName.class), token.capture(), any(Instant.class));
    }
    return token.getValue();
  }

  @Tag("RF-001")
  @Tag("RF-003")
  @Tag("RF-004")
  @Tag("RF-006")
  @Test
  void cuentaConContrasena_cicloCompleto_persisteYAplicaLasReglas() {
    AuthenticationResult registered =
        accountService
            .register(
                new RegisterGuardianCommand(
                    "laura.it@example.com", "Escuela2026", "Laura", null, NOTICE))
            .orElseThrow();

    Guardian stored = guardians.findById(registered.guardianId()).orElseThrow();
    assertThat(stored.passwordHash())
        .hasValueSatisfying(hash -> assertThat(hash).startsWith("$argon2id$"));
    assertThat(stored.hasConsented(ConsentScope.TERMS, NOTICE)).isTrue();
    FamilyGroup group = familyGroups.findById(registered.familyGroupId()).orElseThrow();
    assertThat(group.memberships())
        .singleElement()
        .satisfies(m -> assertThat(m.role()).isEqualTo(MembershipRole.OWNER));
    assertThat(registered.tokens().accessToken().value().split("\\.")).hasSize(3);

    assertThat(accountService.verifyEmail(lastMailedToken(true)).isSuccess()).isTrue();
    assertThat(guardians.findById(registered.guardianId()).orElseThrow().isEmailVerified())
        .isTrue();

    TokenPair rotated = accountService.refresh(registered.tokens().refreshToken()).orElseThrow();
    assertThat(accountService.refresh(registered.tokens().refreshToken()).error().code())
        .isEqualTo("AUT-003");
    assertThat(accountService.refresh(rotated.refreshToken()).error().code()).isEqualTo("AUT-003");

    accountService.requestPasswordReset("laura.it@example.com");
    assertThat(accountService.resetPassword(lastMailedToken(false), "Nueva2027").isSuccess())
        .isTrue();
    assertThat(accountService.login("laura.it@example.com", "Escuela2026").error().code())
        .isEqualTo("AUT-001");
    AuthenticationResult relogged =
        accountService.login("laura.it@example.com", "Nueva2027").orElseThrow();

    assertThat(
            accountService.requestAccountDeletion(relogged.guardianId(), Instant.now()).isSuccess())
        .isTrue();
    assertThat(guardians.findById(relogged.guardianId()).orElseThrow().isDeletionRequested())
        .isTrue();
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM refresh_token WHERE principal_id = ? AND revoked_at IS NULL",
                Long.class,
                relogged.guardianId().value()))
        .isZero();
  }

  @Tag("RF-002")
  @Test
  void cuentaConGoogle_primerIngresoYSiguiente_creaYReutilizaLaCuenta() {
    when(googleVerifier.verify(eq("google-token")))
        .thenReturn(
            Optional.of(new GoogleIdentity("sub-it-1", "jorge.it@example.com", true, "Jorge")));
    when(googleVerifier.verify(eq("otro"))).thenReturn(Optional.empty());

    AuthenticationResult first =
        accountService
            .loginWithGoogle(new GoogleLoginCommand("google-token", NOTICE))
            .orElseThrow();
    AuthenticationResult second =
        accountService.loginWithGoogle(new GoogleLoginCommand("google-token", null)).orElseThrow();

    assertThat(second.guardianId()).isEqualTo(first.guardianId());
    assertThat(guardians.findById(first.guardianId()).orElseThrow().isEmailVerified()).isTrue();
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM external_login WHERE provider = 'google' AND subject = 'sub-it-1'",
                Long.class))
        .isEqualTo(1);
    assertThat(
            accountService.loginWithGoogle(new GoogleLoginCommand("otro", NOTICE)).error().code())
        .isEqualTo("AUT-001");
  }

  @Tag("RF-001")
  @Test
  void register_correoDuplicado_noDejaFilasNuevas() {
    accountService.register(
        new RegisterGuardianCommand("dup.it@example.com", "Escuela2026", "Ana", null, NOTICE));
    Long before = jdbc.queryForObject("SELECT count(*) FROM guardian", Long.class);

    assertThat(
            accountService
                .register(
                    new RegisterGuardianCommand(
                        "DUP.it@example.com", "Escuela2026", "Ana", null, NOTICE))
                .error()
                .code())
        .isEqualTo("AUT-004");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM guardian", Long.class)).isEqualTo(before);
  }
}
