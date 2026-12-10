package mx.saferoute.domain.model.guardian;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import mx.saferoute.domain.common.DisplayName;
import org.junit.jupiter.api.Test;

class GuardianTest {

  private final Instant now = Instant.parse("2026-11-09T12:00:00Z");

  private Guardian newGuardian() {
    Guardian guardian =
        Guardian.registerWithPassword(
            Email.of("Laura@Example.com").orElseThrow(),
            "argon2-hash",
            new DisplayName("Laura"),
            now);
    guardian.pullDomainEvents();
    return guardian;
  }

  @Test
  void emailOf_mayusculasYEspacios_normalizaAMinusculas() {
    assertThat(Email.of("  Laura@Example.COM ").orElseThrow().value())
        .isEqualTo("laura@example.com");
    assertThat(Email.of("sin-arroba").error().code()).isEqualTo("VAL-001");
  }

  @Test
  void requireVerifiedEmail_correoSinVerificar_devuelveAut002() {
    Guardian guardian = newGuardian();

    assertThat(guardian.requireVerifiedEmail().error().code()).isEqualTo("AUT-002");
    guardian.verifyEmail(now);
    assertThat(guardian.requireVerifiedEmail().isSuccess()).isTrue();
  }

  @Test
  void requireConsent_nuevaVersionDelAviso_devuelvePrv001() {
    Guardian guardian = newGuardian();
    guardian.grantConsent(ConsentScope.CHILD_LOCATION, "2026-10", now);

    assertThat(guardian.requireConsent(ConsentScope.CHILD_LOCATION, "2026-10").isSuccess())
        .isTrue();
    assertThat(guardian.requireConsent(ConsentScope.CHILD_LOCATION, "2027-01").error().code())
        .isEqualTo("PRV-001");
  }

  @Test
  void revokeConsent_consentimientoVigente_dejaDeCubrir() {
    Guardian guardian = newGuardian();
    guardian.grantConsent(ConsentScope.CHILD_LOCATION, "2026-10", now);

    guardian.revokeConsent(ConsentScope.CHILD_LOCATION, now.plusSeconds(60));

    assertThat(guardian.hasConsented(ConsentScope.CHILD_LOCATION, "2026-10")).isFalse();
  }

  @Test
  void requestDeletion_solicitudRepetida_emiteUnSoloEvento() {
    Guardian guardian = newGuardian();

    guardian.requestDeletion(now);
    guardian.requestDeletion(now.plusSeconds(60));

    assertThat(guardian.deletionRequestedAt()).contains(now);
    assertThat(guardian.pullDomainEvents())
        .singleElement()
        .isInstanceOf(GuardianDeletionRequested.class);
  }

  @Test
  void registerWithGoogle_cuentaNueva_quedaVerificadaSinContrasena() {
    Guardian guardian =
        Guardian.registerWithGoogle(
            Email.of("jorge@example.com").orElseThrow(), new DisplayName("Jorge"), now);

    assertThat(guardian.isEmailVerified()).isTrue();
    assertThat(guardian.passwordHash()).isEmpty();
  }
}
