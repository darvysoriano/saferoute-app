package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Set;
import mx.saferoute.application.dto.GuardianProfile;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Perfil, aviso vigente y consentimientos del tutor (RF-060, RF-061). */
class ProfileServiceTest {

  private final FamilyServiceFakes fakes = FamilyServiceFakes.create();
  private final ProfileService service = fakes.profileService();

  private Guardian newGuardian() {
    Instant now = fakes.account.clock.instant();
    Guardian guardian =
        Guardian.registerWithPassword(
            new Email("ana@example.com"), "hash", new DisplayName("Ana"), now);
    guardian.grantConsent(ConsentScope.TERMS, AccountServiceFakes.NOTICE_VERSION, now);
    fakes.account.guardians.save(guardian);
    return guardian;
  }

  @Test
  @Tag("RF-060")
  void profile_tutorConTerminos_listaConsentimientoYPendientes() {
    Guardian ana = newGuardian();

    GuardianProfile profile = service.profile(ana.id()).orElseThrow();

    assertThat(profile.email()).isEqualTo("ana@example.com");
    assertThat(profile.isEmailVerified()).isFalse();
    assertThat(profile.currentNoticeVersion()).isEqualTo(AccountServiceFakes.NOTICE_VERSION);
    assertThat(profile.consents())
        .extracting(GuardianProfile.ConsentView::scope)
        .containsExactly(ConsentScope.TERMS);
    assertThat(profile.pendingConsents()).containsExactly(ConsentScope.CHILD_LOCATION);
    assertThat(service.currentNotice())
        .get()
        .extracting(n -> n.url())
        .isEqualTo("https://example.com/aviso");
  }

  @Test
  @Tag("RF-060")
  void grantConsents_versionVigente_registraYQuitaPendientes() {
    Guardian ana = newGuardian();

    GuardianProfile profile =
        service
            .grantConsents(
                ana.id(),
                AccountServiceFakes.NOTICE_VERSION,
                Set.of(ConsentScope.CHILD_LOCATION, ConsentScope.TERMS))
            .orElseThrow();

    assertThat(profile.pendingConsents()).isEmpty();
    assertThat(profile.consents()).hasSize(2);
  }

  @Test
  @Tag("RF-061")
  void grantConsents_versionAnteriorOSinAlcances_falla() {
    Guardian ana = newGuardian();

    assertThat(
            service.grantConsents(ana.id(), "2025-01", Set.of(ConsentScope.TERMS)).error().code())
        .isEqualTo("PRV-001");
    assertThat(
            service
                .grantConsents(ana.id(), AccountServiceFakes.NOTICE_VERSION, Set.of())
                .error()
                .code())
        .isEqualTo("VAL-001");
    fakes.currentNoticeVersion = null;
    assertThat(
            fakes
                .profileService()
                .grantConsents(ana.id(), "x", Set.of(ConsentScope.TERMS))
                .error()
                .code())
        .isEqualTo("PRV-001");
    assertThat(fakes.profileService().profile(ana.id()).orElseThrow().pendingConsents()).isEmpty();
  }

  @Test
  @Tag("RF-061")
  void avisoNuevo_consentimientosAnteriores_quedanPendientes() {
    Guardian ana = newGuardian();
    fakes.currentNoticeVersion = "2026-12";

    assertThat(fakes.profileService().profile(ana.id()).orElseThrow().pendingConsents())
        .containsExactly(ConsentScope.TERMS, ConsentScope.CHILD_LOCATION);
  }

  @Test
  void updateProfile_cambiaNombreYTelefono_yValida() {
    Guardian ana = newGuardian();

    GuardianProfile updated =
        service.updateProfile(ana.id(), "Ana María", "+5215512345678").orElseThrow();
    assertThat(updated.displayName()).isEqualTo("Ana María");
    assertThat(updated.phoneNumber()).isEqualTo("+5215512345678");

    GuardianProfile kept = service.updateProfile(ana.id(), null, null).orElseThrow();
    assertThat(kept.displayName()).isEqualTo("Ana María");
    assertThat(kept.phoneNumber()).isEqualTo("+5215512345678");

    assertThat(service.updateProfile(ana.id(), null, "").orElseThrow().phoneNumber()).isNull();
    assertThat(service.updateProfile(ana.id(), " ", null).isFailure()).isTrue();
    assertThat(service.updateProfile(ana.id(), null, "5512345678").isFailure()).isTrue();
  }

  @Test
  void tutorInexistenteOEnBorrado_respondeAut001() {
    GuardianId unknown = new GuardianId(java.util.UUID.randomUUID());
    assertThat(service.profile(unknown).error().code()).isEqualTo("AUT-001");
    assertThat(service.updateProfile(unknown, "X", null).error().code()).isEqualTo("AUT-001");
    assertThat(
            service
                .grantConsents(
                    unknown, AccountServiceFakes.NOTICE_VERSION, Set.of(ConsentScope.TERMS))
                .error()
                .code())
        .isEqualTo("AUT-001");

    Guardian ana = newGuardian();
    ana.requestDeletion(fakes.account.clock.instant());
    fakes.account.guardians.save(ana);
    Result<GuardianProfile> deleted = service.profile(ana.id());
    assertThat(deleted.isFailure()).isTrue();
  }
}
