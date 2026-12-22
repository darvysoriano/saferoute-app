package mx.saferoute.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.IssuedPairingCode;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.UpdateChildCommand;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.child.BirthYear;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroup;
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
 * Menores y vinculación con los adaptadores reales sobre PostgreSQL 18: perfil, código con su QR,
 * canje con bloqueo de fila, un solo dispositivo activo por menor (uq_device_child_id_active) y
 * baja con desvinculación y data-erasure.
 */
@SpringBootTest(
    classes = InfrastructureTestApplication.class,
    properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers(disabledWithoutDocker = true)
class ChildServiceIntegrationTest {

  private static final String NOTICE = "2026-10";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @Autowired ChildService childService;
  @Autowired GuardianRepository guardians;
  @Autowired FamilyGroupRepository familyGroups;
  @Autowired UnitOfWork unitOfWork;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean AccountMailer mailer;

  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;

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
    group(jorge);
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

  private ChildView createChild(String name) {
    return childService
        .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand(name, 2016))
        .orElseThrow();
  }

  private static PairDeviceCommand pair(String code, String model, String client) {
    return new PairDeviceCommand(code, "motorola", model, "14", "1.0.0", "fcm", true, client);
  }

  private DeviceCredentials pairNewDevice(ChildId childId, String model) {
    String code = childService.issuePairingCode(laura.id(), childId).orElseThrow().pairingCode();
    return childService.pairDevice(pair(code, model, UUID.randomUUID().toString())).orElseThrow();
  }

  private long activeRefreshTokens(DeviceCredentials device) {
    return jdbc.queryForObject(
        "SELECT count(*) FROM refresh_token WHERE principal_type = 'device' AND principal_id = ?"
            + " AND revoked_at IS NULL",
        Long.class,
        device.deviceId().value());
  }

  private long activeDevices(ChildId childId) {
    return jdbc.queryForObject(
        "SELECT count(*) FROM device WHERE child_id = ? AND is_active",
        Long.class,
        childId.value());
  }

  @Test
  @Tag("RF-014")
  void perfilDeMenor_altaEdicionYBaja_persistenYCortanElAccesoDelDispositivo() {
    ChildView sofia = createChild("Sofía");
    ChildView updated =
        childService
            .updateChild(laura.id(), sofia.childId(), new UpdateChildCommand("Sofi", null, false))
            .orElseThrow();
    assertThat(updated.birthYear()).isEqualTo(new BirthYear(2016));
    assertThat(childService.getChild(jorge.id(), sofia.childId()).error().code())
        .isEqualTo("FAM-004");
    DeviceCredentials device = pairNewDevice(sofia.childId(), "moto g54");

    childService.removeChild(laura.id(), sofia.childId()).orElseThrow();

    assertThat(childService.getChild(laura.id(), sofia.childId()).error().code())
        .isEqualTo("CHD-001");
    assertThat(
            jdbc.queryForObject(
                "SELECT is_active FROM child WHERE child_id = ?",
                Boolean.class,
                sofia.childId().value()))
        .isFalse();
    assertThat(activeDevices(sofia.childId())).isZero();
    assertThat(activeRefreshTokens(device)).isZero();
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM scheduled_tasks WHERE task_name = 'data-erasure'"
                    + " AND task_instance = ?",
                Long.class,
                "child:" + sofia.childId().value()))
        .isEqualTo(1);
  }

  @Test
  @Tag("RF-015")
  void issuePairingCode_tutorDelGrupo_registraQuienGeneroElCodigo() {
    ChildView sofia = createChild("Sofía");

    childService.issuePairingCode(laura.id(), sofia.childId()).orElseThrow();

    assertThat(
            jdbc.queryForObject(
                "SELECT created_by_guardian_id FROM pairing_code WHERE child_id = ?",
                java.util.UUID.class,
                sofia.childId().value()))
        .isEqualTo(laura.id().value());
  }

  @Test
  @Tag("RF-015")
  @Tag("RF-016")
  void vinculacion_segundoDispositivo_reemplazaAlPrimeroEnLaBase() {
    ChildView sofia = createChild("Sofía");
    IssuedPairingCode issued =
        childService.issuePairingCode(laura.id(), sofia.childId()).orElseThrow();
    assertThat(
            jdbc.queryForObject(
                "SELECT code_hash FROM pairing_code WHERE child_id = ?",
                String.class,
                sofia.childId().value()))
        .hasSize(64)
        .isNotEqualTo(issued.pairingCode());
    assertThat(issued.qrImage()).startsWith("data:image/png;base64,");
    DeviceCredentials first =
        childService.pairDevice(pair(issued.pairingCode(), "moto g54", "10.0.0.1")).orElseThrow();

    DeviceCredentials second = pairNewDevice(sofia.childId(), "pixel 8");

    assertThat(activeDevices(sofia.childId())).isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT NOT is_active AND unpaired_at IS NOT NULL FROM device WHERE device_id = ?",
                Boolean.class,
                first.deviceId().value()))
        .isTrue();
    assertThat(activeRefreshTokens(first)).isZero();
    assertThat(activeRefreshTokens(second)).isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM pairing_code WHERE child_id = ? AND redeemed_at IS NULL"
                    + " AND is_active",
                Long.class,
                sofia.childId().value()))
        .isZero();
  }

  /** Dos canjes simultáneos del mismo código: el bloqueo de la fila deja pasar solo uno. */
  @Test
  @Tag("RF-015")
  @Tag("RF-016")
  void pairDevice_mismoCodigoEnParalelo_soloUnoTieneExito() throws Exception {
    ChildView sofia = createChild("Sofía");
    String code =
        childService.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();
    CountDownLatch start = new CountDownLatch(1);
    List<Callable<Result<DeviceCredentials>>> attempts = new ArrayList<>();
    for (int i = 0; i < 2; i++) {
      String client = "10.0.1." + i;
      attempts.add(() -> {
        start.await();
        return childService.pairDevice(pair(code, "moto g54", client));
      });
    }
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      List<Future<Result<DeviceCredentials>>> futures = new ArrayList<>();
      for (Callable<Result<DeviceCredentials>> attempt : attempts) {
        futures.add(executor.submit(attempt));
      }
      start.countDown();
      List<Result<DeviceCredentials>> results = new ArrayList<>();
      for (Future<Result<DeviceCredentials>> future : futures) {
        results.add(future.get());
      }

      assertThat(results).filteredOn(Result::isSuccess).hasSize(1);
      assertThat(results)
          .filteredOn(Result::isFailure)
          .singleElement()
          .satisfies(failure -> assertThat(failure.error().code()).isEqualTo("DEV-001"));
      assertThat(activeDevices(sofia.childId())).isEqualTo(1);
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  @Tag("RF-019")
  void unpairDevice_tutor_desvinculaYRevocaEnLaBase() {
    ChildView sofia = createChild("Sofía");
    DeviceCredentials device = pairNewDevice(sofia.childId(), "moto g54");

    childService.unpairDevice(laura.id(), sofia.childId()).orElseThrow();

    assertThat(activeDevices(sofia.childId())).isZero();
    assertThat(activeRefreshTokens(device)).isZero();
  }
}
