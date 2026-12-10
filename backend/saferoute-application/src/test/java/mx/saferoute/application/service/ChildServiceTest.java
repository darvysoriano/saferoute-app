package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.IssuedInvitation;
import mx.saferoute.application.dto.IssuedPairingCode;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.UpdateChildCommand;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.RefreshToken;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.child.BirthYear;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.child.ChildRegistered;
import mx.saferoute.domain.model.child.ChildRemovalRequested;
import mx.saferoute.domain.model.child.PairingCodeIssued;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DevicePaired;
import mx.saferoute.domain.model.device.DeviceUnpaired;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class ChildServiceTest {

  private FamilyServiceFakes fakes;
  private ChildService service;
  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;

  @BeforeEach
  void setUp() {
    fakes = FamilyServiceFakes.create();
    service = fakes.childService();
    laura = fakes.guardian("Laura");
    jorge = fakes.guardian("Jorge");
    lauraGroup = fakes.groupOwnedBy(laura);
  }

  private static String code(Result<?> result) {
    return result.error().code();
  }

  private ChildView createChild(String name) {
    return service
        .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand(name, 2016))
        .orElseThrow();
  }

  private void joinJorge() {
    FamilyService familyService = fakes.service();
    IssuedInvitation invitation =
        familyService.createInvitation(laura.id(), lauraGroup.id(), null).orElseThrow();
    familyService.acceptInvitation(jorge.id(), invitation.token()).orElseThrow();
  }

  private static PairDeviceCommand pair(String pairingCode, String model) {
    return new PairDeviceCommand(
        pairingCode, "motorola", model, "14", "1.0.0", "fcm-token", true, "10.0.0.1");
  }

  private DeviceCredentials pairNewDevice(ChildId childId, String model) {
    String pairingCode = service.issuePairingCode(laura.id(), childId).orElseThrow().pairingCode();
    return service.pairDevice(pair(pairingCode, model)).orElseThrow();
  }

  private long activeRefreshTokens(DeviceCredentials credentials) {
    return fakes.account.refreshTokens.activeCount(credentials.deviceId().value());
  }

  @Nested
  @Tag("RF-014")
  class Profiles {

    /** QA-FAM-06, paso 1. */
    @Test
    void createChild_tutorVerificadoConConsentimiento_registraAlMenor() {
      ChildView sofia = createChild("Sofía");

      assertThat(sofia.familyGroupId()).isEqualTo(lauraGroup.id());
      assertThat(sofia.birthYear()).isEqualTo(new BirthYear(2016));
      assertThat(service.listChildren(laura.id(), lauraGroup.id()).orElseThrow())
          .containsExactly(sofia);
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(ChildRegistered.class);
    }

    @Test
    void createChild_sinAnioDeNacimiento_loDejaVacio() {
      ChildView child =
          service
              .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand("Leo", null))
              .orElseThrow();

      assertThat(child.birthYear()).isNull();
    }

    @Test
    void createChild_tutorSecundario_tambienPuedeDarDeAlta() {
      joinJorge();

      assertThat(
              service
                  .createChild(jorge.id(), lauraGroup.id(), new CreateChildCommand("Leo", null))
                  .isSuccess())
          .isTrue();
    }

    /** QA-AUT-06, RF-003. */
    @Test
    @Tag("RF-003")
    void createChild_correoSinVerificar_respondeAut002() {
      Guardian pending =
          Guardian.registerWithPassword(
              new Email("pend@example.com"),
              "hashed",
              new DisplayName("Pend"),
              fakes.account.clock.instant());
      fakes.account.guardians.save(pending);
      FamilyGroup group = fakes.groupOwnedBy(pending);

      assertThat(
              code(
                  service.createChild(
                      pending.id(), group.id(), new CreateChildCommand("Leo", null))))
          .isEqualTo("AUT-002");
      assertThat(fakes.children.byId).isEmpty();
    }

    /** QA-PRV-01, RF-060. */
    @Test
    void createChild_sinConsentimientoDeUbicacion_respondePrv001() {
      laura.revokeConsent(ConsentScope.CHILD_LOCATION, fakes.account.clock.instant());

      assertThat(
              code(
                  service.createChild(
                      laura.id(), lauraGroup.id(), new CreateChildCommand("Leo", null))))
          .isEqualTo("PRV-001");
    }

    @Test
    void createChild_consentimientoDeUnAvisoAnterior_respondePrv001() {
      fakes.currentNoticeVersion = "2027-01";

      assertThat(
              code(
                  service.createChild(
                      laura.id(), lauraGroup.id(), new CreateChildCommand("Leo", null))))
          .isEqualTo("PRV-001");
    }

    @Test
    void createChild_tutorAjeno_respondeFam004() {
      assertThat(
              code(
                  service.createChild(
                      jorge.id(), lauraGroup.id(), new CreateChildCommand("Leo", null))))
          .isEqualTo("FAM-004");
    }

    @Test
    void createChild_datosInvalidos_respondeVal001() {
      assertThat(
              code(
                  service.createChild(
                      laura.id(), lauraGroup.id(), new CreateChildCommand(" ", null))))
          .isEqualTo("VAL-001");
      assertThat(
              code(
                  service.createChild(
                      laura.id(), lauraGroup.id(), new CreateChildCommand("Leo", 1999))))
          .isEqualTo("VAL-001");
    }

    /** QA-FAM-06, paso 2. */
    @Test
    void getChild_tutorDeOtroGrupo_respondeFam004() {
      ChildView sofia = createChild("Sofía");
      fakes.groupOwnedBy(jorge);

      assertThat(code(service.getChild(jorge.id(), sofia.childId()))).isEqualTo("FAM-004");
    }

    @Test
    void getChild_inexistente_respondeChd001() {
      assertThat(code(service.getChild(laura.id(), ChildId.newId()))).isEqualTo("CHD-001");
    }

    @Test
    void updateChild_soloElNombre_conservaElAnio() {
      ChildView sofia = createChild("Sofía");

      ChildView updated =
          service
              .updateChild(laura.id(), sofia.childId(), new UpdateChildCommand("Sofi", null, false))
              .orElseThrow();

      assertThat(updated.displayName().value()).isEqualTo("Sofi");
      assertThat(updated.birthYear()).isEqualTo(new BirthYear(2016));
    }

    @Test
    void updateChild_borrarAnio_loQuitaYConservaElNombre() {
      ChildView sofia = createChild("Sofía");

      ChildView updated =
          service
              .updateChild(laura.id(), sofia.childId(), new UpdateChildCommand(null, null, true))
              .orElseThrow();

      assertThat(updated.displayName().value()).isEqualTo("Sofía");
      assertThat(updated.birthYear()).isNull();
    }

    @Test
    void updateChild_anioNuevoYBorrarALaVez_respondeVal001() {
      ChildView sofia = createChild("Sofía");

      assertThat(
              code(
                  service.updateChild(
                      laura.id(), sofia.childId(), new UpdateChildCommand(null, 2015, true))))
          .isEqualTo("VAL-001");
    }

    /** QA-PRV-06: la baja corta el acceso del dispositivo y programa el borrado. */
    @Test
    void removeChild_principal_daDeBajaDesvinculaDispositivoYProgramaBorrado() {
      ChildView sofia = createChild("Sofía");
      ChildView leo = createChild("Leo");
      DeviceCredentials device = pairNewDevice(sofia.childId(), "moto g54");

      assertThat(service.removeChild(laura.id(), sofia.childId()).isSuccess()).isTrue();

      assertThat(code(service.getChild(laura.id(), sofia.childId()))).isEqualTo("CHD-001");
      assertThat(service.listChildren(laura.id(), lauraGroup.id()).orElseThrow())
          .containsExactly(leo);
      assertThat(fakes.devices.activeCount(sofia.childId())).isZero();
      assertThat(activeRefreshTokens(device)).isZero();
      assertThat(fakes.erasureScheduler.scheduled).containsExactly(sofia.childId());
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(ChildRemovalRequested.class);
    }

    @Test
    void removeChild_tutorSecundario_respondeFam003SinTocarNada() {
      joinJorge();
      ChildView sofia = createChild("Sofía");

      assertThat(code(service.removeChild(jorge.id(), sofia.childId()))).isEqualTo("FAM-003");
      assertThat(service.getChild(laura.id(), sofia.childId()).isSuccess()).isTrue();
      assertThat(fakes.erasureScheduler.scheduled).isEmpty();
    }

    @Test
    void listChildren_tutorAjeno_respondeFam004() {
      createChild("Sofía");

      assertThat(code(service.listChildren(jorge.id(), lauraGroup.id()))).isEqualTo("FAM-004");
    }
  }

  @Nested
  @Tag("RF-015")
  class PairingCodes {

    @Test
    void issuePairingCode_tutor_emiteSeisDigitosDeQuinceMinutosConQrYGuardaSoloElHash() {
      ChildView sofia = createChild("Sofía");

      IssuedPairingCode issued =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow();

      assertThat(issued.pairingCode()).matches("^\\d{6}$");
      assertThat(issued.expiresAt())
          .isEqualTo(fakes.account.clock.instant().plus(Duration.ofMinutes(15)));
      assertThat(issued.qrContent()).isEqualTo("saferoute://pair?code=" + issued.pairingCode());
      assertThat(issued.qrImage())
          .isEqualTo("data:image/png;base64,QR(" + issued.qrContent() + ")");
      assertThat(fakes.children.byId.get(sofia.childId()).pairingCodes())
          .singleElement()
          .satisfies(
              stored -> assertThat(stored.codeHash()).isEqualTo("sha:" + issued.pairingCode()));
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(PairingCodeIssued.class);
    }

    @Test
    void issuePairingCode_tutorSecundario_tambienPuedeEmitir() {
      joinJorge();
      ChildView sofia = createChild("Sofía");

      assertThat(service.issuePairingCode(jorge.id(), sofia.childId()).isSuccess()).isTrue();
    }

    @Test
    void issuePairingCode_tutorAjenoOMenorInexistente_respondeFam004YChd001() {
      ChildView sofia = createChild("Sofía");

      assertThat(code(service.issuePairingCode(jorge.id(), sofia.childId()))).isEqualTo("FAM-004");
      assertThat(code(service.issuePairingCode(laura.id(), ChildId.newId()))).isEqualTo("CHD-001");
    }

    @Test
    void issuePairingCode_codigoQueChocaConOtroVigente_generaOtro() {
      ChildView sofia = createChild("Sofía");
      ChildView leo = createChild("Leo");
      fakes.pairingCodes.queued.add("482913");
      service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow();
      fakes.pairingCodes.queued.addAll(List.of("482913", "559900"));

      assertThat(service.issuePairingCode(laura.id(), leo.childId()).orElseThrow().pairingCode())
          .isEqualTo("559900");
    }

    @Test
    void issuePairingCode_segundoCodigo_invalidaElAnterior() {
      ChildView sofia = createChild("Sofía");
      String first =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
      service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow();

      assertThat(code(service.pairDevice(pair(first, "moto g54")))).isEqualTo("DEV-001");
    }
  }

  @Nested
  @Tag("RF-015")
  class Pairing {

    /** QA-FAM-07, pasos 2 y 3. */
    @Test
    void pairDevice_codigoVigente_vinculaYEntregaCredencialesDeUnSoloUso() {
      ChildView sofia = createChild("Sofía");
      String pairingCode =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
      fakes.account.clock.advance(Duration.ofMinutes(10));

      DeviceCredentials credentials =
          service.pairDevice(pair(pairingCode, "moto g54")).orElseThrow();

      assertThat(credentials.childId()).isEqualTo(sofia.childId());
      assertThat(credentials.childDisplayName().value()).isEqualTo("Sofía");
      assertThat(credentials.accessToken().value())
          .isEqualTo("jwt-for-" + credentials.deviceId().value());
      Device device = fakes.devices.byId.get(credentials.deviceId());
      assertThat(device.isActive()).isTrue();
      assertThat(device.pushToken()).contains("fcm-token");
      RefreshToken refresh =
          fakes.account.refreshTokens.findByHash("sha:" + credentials.refreshToken()).orElseThrow();
      assertThat(refresh.principalType()).isEqualTo(PrincipalType.DEVICE);
      assertThat(refresh.expiresAt()).isNull();
      assertThat(fakes.account.publisher.published).hasAtLeastOneElementOfType(DevicePaired.class);

      assertThat(code(service.pairDevice(pair(pairingCode, "otro")))).isEqualTo("DEV-001");
    }

    /** QA-FAM-07, paso 4. */
    @Test
    void pairDevice_quinceMinutosYUnSegundoDespues_respondeDev001() {
      ChildView sofia = createChild("Sofía");
      String pairingCode =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
      fakes.account.clock.advance(Duration.ofMinutes(15).plusSeconds(1));

      assertThat(code(service.pairDevice(pair(pairingCode, "moto g54")))).isEqualTo("DEV-001");
      assertThat(fakes.devices.byId).isEmpty();
    }

    /** QA-FAM-08. */
    @Test
    void pairDevice_sextoIntentoErroneo_respondeDev003AunConCodigoValido() {
      ChildView sofia = createChild("Sofía");
      String valid =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
      for (int attempt = 0; attempt < 5; attempt++) {
        assertThat(code(service.pairDevice(pair("000000", "moto g54")))).isEqualTo("DEV-001");
      }

      assertThat(code(service.pairDevice(pair(valid, "moto g54")))).isEqualTo("DEV-003");
      assertThat(
              service
                  .pairDevice(
                      new PairDeviceCommand(
                          valid, "motorola", "moto g54", "14", "1.0.0", null, true, "10.0.0.2"))
                  .isSuccess())
          .isTrue();
    }

    @Test
    void pairDevice_codigoMalFormado_respondeDev001YCuentaComoFallo() {
      assertThat(code(service.pairDevice(pair("12ab", "moto g54")))).isEqualTo("DEV-001");
      assertThat(fakes.attemptLimiter.failures).containsEntry("10.0.0.1", 1);
    }

    /** QA-FAM-11. */
    @Test
    @Tag("RF-017")
    void pairDevice_sinGooglePlayServices_respondeDev004SinConsumirElCodigo() {
      ChildView sofia = createChild("Sofía");
      String pairingCode =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();

      assertThat(
              code(
                  service.pairDevice(
                      new PairDeviceCommand(
                          pairingCode, "huawei", "p40", "10", "1.0.0", null, false, "10.0.0.1"))))
          .isEqualTo("DEV-004");
      assertThat(service.pairDevice(pair(pairingCode, "moto g54")).isSuccess()).isTrue();
    }

    @Test
    void pairDevice_datosDelDispositivoInvalidos_respondeVal001() {
      ChildView sofia = createChild("Sofía");
      String pairingCode =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();

      assertThat(code(service.pairDevice(pair(pairingCode, " ")))).isEqualTo("VAL-001");
      assertThat(code(service.pairDevice(pair(pairingCode, "x".repeat(51))))).isEqualTo("VAL-001");
    }

    @Test
    void pairDevice_menorDadoDeBaja_respondeDev001() {
      ChildView sofia = createChild("Sofía");
      String pairingCode =
          service.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
      service.removeChild(laura.id(), sofia.childId()).orElseThrow();

      assertThat(code(service.pairDevice(pair(pairingCode, "moto g54")))).isEqualTo("DEV-001");
    }
  }

  @Nested
  @Tag("RF-016")
  class SingleDevice {

    /** QA-FAM-09. */
    @Test
    void pairDevice_segundoDispositivo_desvinculaAlAnteriorYRevocaSusTokens() {
      ChildView sofia = createChild("Sofía");
      DeviceCredentials first = pairNewDevice(sofia.childId(), "moto g54");

      DeviceCredentials second = pairNewDevice(sofia.childId(), "pixel 8");

      assertThat(fakes.devices.activeCount(sofia.childId())).isEqualTo(1);
      assertThat(fakes.devices.byId.get(first.deviceId()).unpairedAt()).isPresent();
      assertThat(fakes.devices.byId.get(second.deviceId()).isActive()).isTrue();
      assertThat(activeRefreshTokens(first)).isZero();
      assertThat(activeRefreshTokens(second)).isEqualTo(1);
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(DeviceUnpaired.class);
    }

    @Test
    void pairDevice_dispositivosDeMenoresDistintos_conviven() {
      ChildView sofia = createChild("Sofía");
      ChildView leo = createChild("Leo");

      pairNewDevice(sofia.childId(), "moto g54");
      pairNewDevice(leo.childId(), "pixel 8");

      assertThat(fakes.devices.activeCount(sofia.childId())).isEqualTo(1);
      assertThat(fakes.devices.activeCount(leo.childId())).isEqualTo(1);
    }
  }

  @Nested
  @Tag("RF-019")
  class Unpairing {

    /** QA-FAM-13 (parte del servidor). */
    @Test
    void unpairDevice_cualquierTutor_desvinculaYRevocaLosTokens() {
      joinJorge();
      ChildView sofia = createChild("Sofía");
      DeviceCredentials device = pairNewDevice(sofia.childId(), "moto g54");

      assertThat(service.unpairDevice(jorge.id(), sofia.childId()).isSuccess()).isTrue();

      assertThat(fakes.devices.activeCount(sofia.childId())).isZero();
      assertThat(activeRefreshTokens(device)).isZero();
    }

    @Test
    void unpairDevice_sinDispositivo_esIdempotente() {
      ChildView sofia = createChild("Sofía");

      assertThat(service.unpairDevice(laura.id(), sofia.childId()).isSuccess()).isTrue();
    }

    @Test
    void unpairDevice_tutorAjeno_respondeFam004() {
      ChildView sofia = createChild("Sofía");
      DeviceCredentials device = pairNewDevice(sofia.childId(), "moto g54");

      assertThat(code(service.unpairDevice(jorge.id(), sofia.childId()))).isEqualTo("FAM-004");
      assertThat(fakes.devices.byId.get(device.deviceId()).isActive()).isTrue();
    }
  }

  @Nested
  @Tag("RF-016")
  class DeviceTokenRefresh {

    private DeviceCredentials pairSofia(VigilanceScenario scenario, ChildService children) {
      String code =
          children
              .issuePairingCode(scenario.laura.id(), scenario.sofia.childId())
              .orElseThrow()
              .pairingCode();
      return children
          .pairDevice(
              new PairDeviceCommand(
                  code,
                  "motorola",
                  "g54",
                  "14",
                  "1.0.0",
                  null,
                  true,
                  java.util.UUID.randomUUID().toString()))
          .orElseThrow();
    }

    @Test
    void refreshDeviceTokens_rotaYDetectaReutilizacion() {
      VigilanceScenario scenario = new VigilanceScenario();
      ChildService children = scenario.fakes.childService();
      DeviceCredentials credentials = pairSofia(scenario, children);

      var rotated = children.refreshDeviceTokens(credentials.refreshToken()).orElseThrow();

      assertThat(rotated.refreshToken()).isNotEqualTo(credentials.refreshToken());
      assertThat(children.refreshDeviceTokens(credentials.refreshToken()).error().code())
          .isEqualTo("AUT-003");
      // La reutilización revocó la familia: el token rotado ya tampoco sirve.
      assertThat(children.refreshDeviceTokens(rotated.refreshToken()).error().code())
          .isEqualTo("AUT-003");
      assertThat(children.refreshDeviceTokens("desconocido").error().code()).isEqualTo("AUT-001");
    }

    @Test
    void refreshDeviceTokens_dispositivoDesvinculadoOTokenDeTutor_falla() {
      VigilanceScenario scenario = new VigilanceScenario();
      ChildService children = scenario.fakes.childService();
      DeviceCredentials credentials = pairSofia(scenario, children);
      children.unpairDevice(scenario.laura.id(), scenario.sofia.childId()).orElseThrow();
      // Desvincular revoca sus tokens: se rechaza como token ya consumido.
      assertThat(children.refreshDeviceTokens(credentials.refreshToken()).isFailure()).isTrue();

      var guardian =
          scenario
              .fakes
              .account
              .service()
              .register(
                  new mx.saferoute.application.dto.RegisterGuardianCommand(
                      "ana@example.com",
                      "Escuela2026",
                      "Ana",
                      null,
                      AccountServiceFakes.NOTICE_VERSION))
              .orElseThrow();
      assertThat(children.refreshDeviceTokens(guardian.tokens().refreshToken()).error().code())
          .isEqualTo("AUT-001");
    }
  }
}
