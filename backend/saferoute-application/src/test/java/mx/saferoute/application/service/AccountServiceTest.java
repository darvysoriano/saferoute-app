package mx.saferoute.application.service;

import static mx.saferoute.application.service.AccountServiceFakes.NOTICE_VERSION;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import mx.saferoute.application.dto.AuthenticationResult;
import mx.saferoute.application.dto.GoogleLoginCommand;
import mx.saferoute.application.dto.RegisterGuardianCommand;
import mx.saferoute.application.dto.TokenPair;
import mx.saferoute.application.port.GoogleIdentity;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.family.FamilyGroupCreated;
import mx.saferoute.domain.model.family.MembershipRole;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianDeletionRequested;
import mx.saferoute.domain.model.guardian.GuardianRegistered;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Casos de uso de la cuenta (RF-001 a RF-006); los nombres de QA remiten a la ETS §5.6. */
class AccountServiceTest {

  private AccountServiceFakes fakes;
  private AccountService service;

  @BeforeEach
  void setUp() {
    fakes = AccountServiceFakes.create();
    service = fakes.service();
  }

  private static RegisterGuardianCommand registration(String email, String password) {
    return new RegisterGuardianCommand(email, password, "Laura", "+5215512345678", NOTICE_VERSION);
  }

  private AuthenticationResult registerLaura() {
    return service.register(registration("laura@example.com", "Escuela2026")).orElseThrow();
  }

  private Guardian guardian(AuthenticationResult result) {
    return fakes.guardians.findById(result.guardianId()).orElseThrow();
  }

  @Tag("RF-001")
  @Tag("RF-005")
  @Nested
  class Register {

    /** QA-AUT-01. */
    @Test
    void register_datosValidos_creaCuentaGrupoConsentimientoYEnviaVerificacion() {
      AuthenticationResult result = registerLaura();

      Guardian guardian = guardian(result);
      assertThat(result.isNewAccount()).isTrue();
      assertThat(result.isEmailVerified()).isFalse();
      assertThat(guardian.passwordHash()).contains("hashed:Escuela2026");
      assertThat(guardian.hasConsented(ConsentScope.TERMS, NOTICE_VERSION)).isTrue();
      assertThat(fakes.familyGroups.findById(result.familyGroupId()).orElseThrow().memberships())
          .singleElement()
          .satisfies(m -> assertThat(m.role()).isEqualTo(MembershipRole.OWNER));
      assertThat(fakes.mailer.last().kind()).isEqualTo("verification");
      assertThat(fakes.mailer.last().expiresAt())
          .isEqualTo(fakes.clock.instant().plus(Duration.ofHours(24)));
      assertThat(fakes.publisher.published)
          .extracting(DomainEvent::getClass)
          .contains(GuardianRegistered.class, FamilyGroupCreated.class);
      assertThat(result.tokens().refreshToken()).isNotBlank();
    }

    /** QA-AUT-02. */
    @Test
    void register_correoYaRegistradoConOtrasMayusculas_devuelveAut004() {
      registerLaura();

      Result<AuthenticationResult> second =
          service.register(registration("Laura@Example.com", "Escuela2026"));

      assertThat(second.error().code()).isEqualTo("AUT-004");
      assertThat(fakes.guardians.byId).hasSize(1);
    }

    /** QA-AUT-03. */
    @ParameterizedTest
    @ValueSource(strings = {"abc12", "abcdefgh", "12345678"})
    void register_contrasenaFueraDePolitica_devuelveVal001(String password) {
      Result<AuthenticationResult> result =
          service.register(registration("laura@example.com", password));

      assertThat(result.error().code()).isEqualTo("VAL-001");
      assertThat(fakes.guardians.byId).isEmpty();
      assertThat(fakes.mailer.sent).isEmpty();
    }

    @Test
    void register_versionDelAvisoDesactualizada_devuelvePrv001() {
      Result<AuthenticationResult> result =
          service.register(
              new RegisterGuardianCommand(
                  "laura@example.com", "Escuela2026", "Laura", null, "2025-01"));

      assertThat(result.error().code()).isEqualTo("PRV-001");
    }

    @Test
    void register_telefonoFueraDeE164_devuelveVal001() {
      Result<AuthenticationResult> result =
          service.register(
              new RegisterGuardianCommand(
                  "laura@example.com", "Escuela2026", "Laura", "5512345678", NOTICE_VERSION));

      assertThat(result.error().code()).isEqualTo("VAL-001");
    }
  }

  @Tag("RF-001")
  @Nested
  class Login {

    @Test
    void login_credencialesCorrectas_entregaTokensConLaHoraDeAutenticacion() {
      registerLaura();
      fakes.clock.advance(Duration.ofHours(1));

      AuthenticationResult result = service.login("LAURA@example.com", "Escuela2026").orElseThrow();

      assertThat(result.isNewAccount()).isFalse();
      assertThat(fakes.tokenService.lastAuthenticatedAt).isEqualTo(fakes.clock.instant());
    }

    @Test
    void login_contrasenaIncorrectaOCorreoInexistente_devuelveAut001() {
      registerLaura();

      assertThat(service.login("laura@example.com", "Otra2026").error().code())
          .isEqualTo("AUT-001");
      assertThat(service.login("nadie@example.com", "Escuela2026").error().code())
          .isEqualTo("AUT-001");
    }

    @Test
    void login_cuentaSoloConGoogle_devuelveAut001() {
      fakes.google.identities.put(
          "id-token", new GoogleIdentity("sub-1", "jorge@example.com", true, "Jorge"));
      service.loginWithGoogle(new GoogleLoginCommand("id-token", NOTICE_VERSION));

      assertThat(service.login("jorge@example.com", "cualquiera1").error().code())
          .isEqualTo("AUT-001");
    }
  }

  @Tag("RF-002")
  @Nested
  class Google {

    /** QA-AUT-04. */
    @Test
    void loginWithGoogle_identidadNueva_creaCuentaVerificadaYLaReutiliza() {
      fakes.google.identities.put(
          "id-token", new GoogleIdentity("sub-1", "jorge@example.com", true, "Jorge"));

      AuthenticationResult first =
          service.loginWithGoogle(new GoogleLoginCommand("id-token", NOTICE_VERSION)).orElseThrow();
      AuthenticationResult second =
          service.loginWithGoogle(new GoogleLoginCommand("id-token", null)).orElseThrow();

      assertThat(first.isNewAccount()).isTrue();
      assertThat(first.isEmailVerified()).isTrue();
      assertThat(guardian(first).passwordHash()).isEmpty();
      assertThat(second.guardianId()).isEqualTo(first.guardianId());
      assertThat(second.isNewAccount()).isFalse();
      assertThat(fakes.guardians.byId).hasSize(1);
    }

    /** QA-AUT-05. */
    @Test
    void loginWithGoogle_tokenRechazadoPorElVerificador_devuelveAut001() {
      assertThat(
              service
                  .loginWithGoogle(new GoogleLoginCommand("invalido", NOTICE_VERSION))
                  .error()
                  .code())
          .isEqualTo("AUT-001");
    }

    @Test
    void loginWithGoogle_correoNoVerificadoPorGoogle_devuelveAut001() {
      fakes.google.identities.put(
          "id-token", new GoogleIdentity("sub-1", "jorge@example.com", false, null));

      assertThat(
              service
                  .loginWithGoogle(new GoogleLoginCommand("id-token", NOTICE_VERSION))
                  .error()
                  .code())
          .isEqualTo("AUT-001");
    }

    @Test
    void loginWithGoogle_cuentaNuevaSinAceptarElAviso_devuelvePrv001() {
      fakes.google.identities.put(
          "id-token", new GoogleIdentity("sub-1", "jorge@example.com", true, null));

      assertThat(service.loginWithGoogle(new GoogleLoginCommand("id-token", null)).error().code())
          .isEqualTo("PRV-001");
    }

    @Test
    void loginWithGoogle_correoDeCuentaConContrasena_vinculaYVerificaElCorreo() {
      AuthenticationResult registered = registerLaura();
      fakes.google.identities.put(
          "id-token", new GoogleIdentity("sub-9", "laura@example.com", true, "Laura"));

      AuthenticationResult result =
          service.loginWithGoogle(new GoogleLoginCommand("id-token", null)).orElseThrow();

      assertThat(result.guardianId()).isEqualTo(registered.guardianId());
      assertThat(guardian(result).isEmailVerified()).isTrue();
      assertThat(fakes.externalLogins.findGuardianId("google", "sub-9"))
          .contains(registered.guardianId());
    }
  }

  @Tag("RF-003")
  @Nested
  class EmailVerification {

    /** QA-AUT-06. */
    @Test
    void verifyEmail_tokenVigente_verificaElCorreoYConsumeElToken() {
      AuthenticationResult result = registerLaura();
      String token = fakes.mailer.last().rawToken();

      assertThat(service.verifyEmail(token).isSuccess()).isTrue();
      assertThat(guardian(result).isEmailVerified()).isTrue();
      assertThat(guardian(result).requireVerifiedEmail().isSuccess()).isTrue();
      assertThat(service.verifyEmail(token).error().code()).isEqualTo("AUT-006");
    }

    /** QA-AUT-07. */
    @Test
    void verifyEmail_tokenConMasDeVeinticuatroHoras_devuelveAut006() {
      registerLaura();
      String token = fakes.mailer.last().rawToken();
      fakes.clock.advance(Duration.ofHours(24).plusMinutes(1));

      assertThat(service.verifyEmail(token).error().code()).isEqualTo("AUT-006");
    }

    @Test
    void resendEmailVerification_enlaceAnterior_dejaDeValer() {
      AuthenticationResult result = registerLaura();
      String first = fakes.mailer.last().rawToken();

      service.resendEmailVerification(result.guardianId());

      assertThat(service.verifyEmail(first).error().code()).isEqualTo("AUT-006");
      assertThat(service.verifyEmail(fakes.mailer.last().rawToken()).isSuccess()).isTrue();
    }
  }

  @Tag("RF-004")
  @Nested
  class PasswordReset {

    /** QA-AUT-08. */
    @Test
    void requestPasswordReset_correoInexistente_noEnviaNadaNiFalla() {
      service.requestPasswordReset("nadie@example.com");

      assertThat(fakes.mailer.sent).isEmpty();
    }

    /** QA-AUT-09. */
    @Test
    void resetPassword_tokenVigente_cambiaLaContrasenaYRevocaLasSesiones() {
      AuthenticationResult registered = registerLaura();
      service.requestPasswordReset("laura@example.com");
      String token = fakes.mailer.last().rawToken();

      assertThat(service.resetPassword(token, "Nueva2027").isSuccess()).isTrue();

      assertThat(service.login("laura@example.com", "Escuela2026").error().code())
          .isEqualTo("AUT-001");
      assertThat(service.login("laura@example.com", "Nueva2027").isSuccess()).isTrue();
      assertThat(service.refresh(registered.tokens().refreshToken()).error().code())
          .isEqualTo("AUT-003");
      assertThat(service.resetPassword(token, "Otra2028").error().code()).isEqualTo("AUT-006");
    }

    /** QA-AUT-10. */
    @Test
    void resetPassword_tokenConMasDeSesentaMinutos_devuelveAut006() {
      registerLaura();
      service.requestPasswordReset("laura@example.com");
      String token = fakes.mailer.last().rawToken();
      fakes.clock.advance(Duration.ofMinutes(61));

      assertThat(service.resetPassword(token, "Nueva2027").error().code()).isEqualTo("AUT-006");
    }

    @Test
    void resetPassword_contrasenaDebil_devuelveVal001SinConsumirElToken() {
      registerLaura();
      service.requestPasswordReset("laura@example.com");
      String token = fakes.mailer.last().rawToken();

      assertThat(service.resetPassword(token, "corta").error().code()).isEqualTo("VAL-001");
      assertThat(service.resetPassword(token, "Nueva2027").isSuccess()).isTrue();
    }
  }

  @Tag("RF-001")
  @Tag("RF-002")
  @Nested
  class RefreshTokens {

    @Test
    void refresh_tokenVigente_rotaYConservaLaHoraDeAutenticacion() {
      AuthenticationResult registered = registerLaura();
      var authenticatedAt = fakes.clock.instant();
      fakes.clock.advance(Duration.ofHours(2));

      TokenPair rotated = service.refresh(registered.tokens().refreshToken()).orElseThrow();

      assertThat(rotated.refreshToken()).isNotEqualTo(registered.tokens().refreshToken());
      assertThat(fakes.tokenService.lastAuthenticatedAt).isEqualTo(authenticatedAt);
      assertThat(service.refresh(rotated.refreshToken()).isSuccess()).isTrue();
    }

    @Test
    void refresh_tokenYaRotado_revocaLaFamiliaYDevuelveAut003() {
      AuthenticationResult registered = registerLaura();
      TokenPair rotated = service.refresh(registered.tokens().refreshToken()).orElseThrow();

      Result<TokenPair> reuse = service.refresh(registered.tokens().refreshToken());

      assertThat(reuse.error().code()).isEqualTo("AUT-003");
      assertThat(service.refresh(rotated.refreshToken()).error().code()).isEqualTo("AUT-003");
    }

    @Test
    void refresh_tokenVencido_devuelveAut001() {
      AuthenticationResult registered = registerLaura();
      fakes.clock.advance(Duration.ofDays(30));

      assertThat(service.refresh(registered.tokens().refreshToken()).error().code())
          .isEqualTo("AUT-001");
    }

    @Test
    void logout_tokenDeLaSesion_revocaSuFamilia() {
      AuthenticationResult registered = registerLaura();

      service.logout(registered.tokens().refreshToken());

      assertThat(fakes.refreshTokens.activeCount(registered.guardianId().value())).isZero();
    }
  }

  @Tag("RF-006")
  @Nested
  class AccountDeletion {

    /** QA-AUT-11. */
    @Test
    void requestAccountDeletion_inicioDeSesionDeHaceVeinteMinutos_devuelveAut007() {
      AuthenticationResult registered = registerLaura();
      var authenticatedAt = fakes.clock.instant();
      fakes.clock.advance(Duration.ofMinutes(20));

      assertThat(
              service
                  .requestAccountDeletion(registered.guardianId(), authenticatedAt)
                  .error()
                  .code())
          .isEqualTo("AUT-007");
      assertThat(guardian(registered).isDeletionRequested()).isFalse();
    }

    /** QA-AUT-12. */
    @Test
    void
        requestAccountDeletion_reautenticadoHaceUnMinuto_marcaLaCuentaRevocaSesionesYPublicaEvento() {
      AuthenticationResult registered = registerLaura();
      var authenticatedAt = fakes.clock.instant();
      fakes.clock.advance(Duration.ofMinutes(1));
      fakes.publisher.published.clear();

      assertThat(
              service.requestAccountDeletion(registered.guardianId(), authenticatedAt).isSuccess())
          .isTrue();

      assertThat(guardian(registered).isDeletionRequested()).isTrue();
      assertThat(fakes.refreshTokens.activeCount(registered.guardianId().value())).isZero();
      assertThat(fakes.publisher.published)
          .singleElement()
          .isInstanceOf(GuardianDeletionRequested.class);
      assertThat(service.login("laura@example.com", "Escuela2026").error().code())
          .isEqualTo("AUT-001");
    }
  }
}
