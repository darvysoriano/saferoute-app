package mx.saferoute.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DestinationCommand;
import mx.saferoute.application.dto.DestinationView;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.DeviceGeofences;
import mx.saferoute.application.dto.DeviceStatusCommand;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.ScheduleCommand;
import mx.saferoute.application.dto.ScheduleView;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.destination.DestinationCreated;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.destination.DestinationRemoved;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.Guardian;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** El reloj de las pruebas es el lunes 2026-11-09 a las 12:00 UTC (06:00 en Ciudad de México). */
class DestinationServiceTest {

  private static final Set<DayOfWeek> WEEKDAYS =
      EnumSet.of(
          DayOfWeek.MONDAY,
          DayOfWeek.TUESDAY,
          DayOfWeek.WEDNESDAY,
          DayOfWeek.THURSDAY,
          DayOfWeek.FRIDAY);

  private FamilyServiceFakes fakes;
  private DestinationService service;
  private Guardian laura;
  private Guardian jorge;
  private FamilyGroup lauraGroup;
  private ChildView sofia;
  private ChildView leo;

  @BeforeEach
  void setUp() {
    fakes = FamilyServiceFakes.create();
    service = fakes.destinationService();
    laura = fakes.guardian("Laura");
    jorge = fakes.guardian("Jorge");
    lauraGroup = fakes.groupOwnedBy(laura);
    fakes.groupOwnedBy(jorge);
    sofia = child("Sofía");
    leo = child("Leo");
  }

  private ChildView child(String name) {
    return fakes
        .childService()
        .createChild(laura.id(), lauraGroup.id(), new CreateChildCommand(name, 2016))
        .orElseThrow();
  }

  private static String code(Result<?> result) {
    return result.error().code();
  }

  private static ScheduleCommand weekly(String start, String end, String expected) {
    return new ScheduleCommand(
        "weekly",
        null,
        WEEKDAYS,
        LocalTime.parse(start),
        LocalTime.parse(end),
        expected == null ? null : LocalTime.parse(expected),
        null);
  }

  private static ScheduleCommand school() {
    return weekly("07:00", "14:00", "07:30");
  }

  private static DestinationCommand command(
      String name, List<ChildView> children, ScheduleCommand... schedules) {
    return new DestinationCommand(
        name,
        "school",
        "Av. Insurgentes Sur 1234, Ciudad de México",
        19.371234,
        -99.178456,
        null,
        "America/Mexico_City",
        children.stream().map(child -> child.childId().value()).toList(),
        List.of(schedules));
  }

  private DestinationView create(String name, ChildView... children) {
    return service
        .createDestination(laura.id(), lauraGroup.id(), command(name, List.of(children), school()))
        .orElseThrow();
  }

  private Result<DestinationView> tryCreate(DestinationCommand command) {
    return service.createDestination(laura.id(), lauraGroup.id(), command);
  }

  private DeviceId pairDevice(ChildView child) {
    ChildService childService = fakes.childService();
    String pairingCode =
        childService.issuePairingCode(laura.id(), child.childId()).orElseThrow().pairingCode();
    DeviceCredentials credentials =
        childService
            .pairDevice(
                new PairDeviceCommand(
                    pairingCode, "motorola", "moto g54", "14", "1.0.0", null, true, "10.0.0.1"))
            .orElseThrow();
    return credentials.deviceId();
  }

  private Result<Integer> heartbeat(DeviceId deviceId, int appliedVersion) {
    return fakes
        .deviceService()
        .reportStatus(deviceId, new DeviceStatusCommand("always", true, true, 80, appliedVersion));
  }

  private boolean isSynced(DestinationId destinationId, ChildView child) {
    return service.getDestination(laura.id(), destinationId).orElseThrow().syncStatus().stream()
        .filter(status -> status.childId().equals(child.childId()))
        .findFirst()
        .orElseThrow()
        .isSynced();
  }

  @Nested
  @Tag("RF-020")
  @Tag("RF-021")
  @Tag("RF-022")
  class Creation {

    @Test
    void createDestination_datosValidos_creaElDestinoActivoConSusMenores() {
      DestinationView school = create("Escuela", sofia, leo);

      assertThat(school.familyGroupId()).isEqualTo(lauraGroup.id());
      assertThat(school.name()).isEqualTo("Escuela");
      assertThat(school.icon()).isEqualTo("school");
      assertThat(school.radiusMeters()).isEqualTo(150);
      assertThat(school.timeZoneId()).isEqualTo("America/Mexico_City");
      assertThat(school.status()).isEqualTo("active");
      assertThat(school.configVersion()).isEqualTo(1);
      assertThat(school.childIds()).containsExactlyInAnyOrder(sofia.childId(), leo.childId());
      assertThat(school.schedules())
          .singleElement()
          .satisfies(schedule -> assertThat(schedule.toleranceMinutes()).isEqualTo(15));
      assertThat(school.createdAt()).isNotNull();
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(DestinationCreated.class);
    }

    @Test
    void createDestination_tutorSecundario_tambienAdministraDestinos() {
      String token =
          fakes.service().createInvitation(laura.id(), lauraGroup.id(), null).orElseThrow().token();
      fakes.service().acceptInvitation(jorge.id(), token).orElseThrow();

      assertThat(
              service
                  .createDestination(
                      jorge.id(), lauraGroup.id(), command("Casa", List.of(sofia), school()))
                  .isSuccess())
          .isTrue();
    }

    @Test
    void createDestination_tutorAjenoOGrupoInexistente_respondeFam004YFam001() {
      assertThat(
              code(
                  service.createDestination(
                      jorge.id(), lauraGroup.id(), command("Escuela", List.of(sofia), school()))))
          .isEqualTo("FAM-004");
      assertThat(
              code(
                  service.createDestination(
                      laura.id(),
                      FamilyGroupId.newId(),
                      command("Escuela", List.of(sofia), school()))))
          .isEqualTo("FAM-001");
    }

    /** RF-021. */
    @Test
    void createDestination_radioFueraDeRango_respondeVal001() {
      for (int radius : new int[] {99, 1001}) {
        DestinationCommand base = command("Escuela", List.of(sofia), school());
        DestinationCommand outOfRange =
            new DestinationCommand(
                base.name(),
                base.icon(),
                base.address(),
                base.latitude(),
                base.longitude(),
                radius,
                base.timeZoneId(),
                base.childIds(),
                base.schedules());
        assertThat(code(tryCreate(outOfRange))).isEqualTo("VAL-001");
      }
    }

    @Test
    void createDestination_datosInvalidos_respondeVal001() {
      List<UUID> children = List.of(sofia.childId().value());
      List<ScheduleCommand> schedules = List.of(school());
      List<DestinationCommand> invalid = new ArrayList<>();
      invalid.add(
          new DestinationCommand(
              " ", "school", null, 19.3, -99.1, null, "America/Mexico_City", children, schedules));
      invalid.add(
          new DestinationCommand(
              "Escuela",
              "castle",
              null,
              19.3,
              -99.1,
              null,
              "America/Mexico_City",
              children,
              schedules));
      invalid.add(
          new DestinationCommand(
              "Escuela",
              "school",
              null,
              91,
              -99.1,
              null,
              "America/Mexico_City",
              children,
              schedules));
      invalid.add(
          new DestinationCommand(
              "Escuela",
              "school",
              "x".repeat(501),
              19.3,
              -99.1,
              null,
              "America/Mexico_City",
              children,
              schedules));
      invalid.add(
          new DestinationCommand(
              "Escuela",
              "school",
              null,
              19.3,
              -99.1,
              null,
              "America/Mexico_City",
              List.of(),
              schedules));
      invalid.add(
          new DestinationCommand(
              "Escuela",
              "school",
              null,
              19.3,
              -99.1,
              null,
              "America/Mexico_City",
              children,
              List.of()));

      assertThat(invalid)
          .allSatisfy(command -> assertThat(code(tryCreate(command))).isEqualTo("VAL-001"));
    }

    /** RF-022: solo menores activos del mismo grupo. */
    @Test
    void createDestination_menorDeOtroGrupoOInexistente_respondeVal001() {
      FamilyGroup jorgeGroup = fakes.account.familyGroups.findByActiveMember(jorge.id()).getFirst();
      ChildView jorgeChild =
          fakes
              .childService()
              .createChild(jorge.id(), jorgeGroup.id(), new CreateChildCommand("Ana", null))
              .orElseThrow();

      assertThat(code(tryCreate(command("Escuela", List.of(jorgeChild), school()))))
          .isEqualTo("VAL-001");
      fakes.childService().removeChild(laura.id(), leo.childId()).orElseThrow();
      assertThat(code(tryCreate(command("Escuela", List.of(leo), school())))).isEqualTo("VAL-001");
    }
  }

  @Nested
  @Tag("RF-023")
  @Tag("RF-024")
  class Windows {

    /** QA del RF-023: hora esperada fuera de la ventana. */
    @Test
    void createDestination_horaEsperadaFueraDeLaVentana_respondeDst003() {
      assertThat(
              code(
                  tryCreate(command("Escuela", List.of(sofia), weekly("07:00", "14:00", "06:59")))))
          .isEqualTo("DST-003");
      assertThat(
              code(
                  tryCreate(command("Escuela", List.of(sofia), weekly("07:00", "14:00", "14:01")))))
          .isEqualTo("DST-003");
    }

    @Test
    void createDestination_ventanaInvertidaOToleranciaFueraDeRango_respondeVal001() {
      assertThat(
              code(tryCreate(command("Escuela", List.of(sofia), weekly("14:00", "07:00", null)))))
          .isEqualTo("VAL-001");
      ScheduleCommand lowTolerance =
          new ScheduleCommand(
              "weekly", null, WEEKDAYS, LocalTime.of(7, 0), LocalTime.of(14, 0), null, 4);
      assertThat(code(tryCreate(command("Escuela", List.of(sofia), lowTolerance))))
          .isEqualTo("VAL-001");
    }

    /** RF-024: fecha única o días de la semana, sin mezclarlos. */
    @Test
    void createDestination_recurrenciaIncompletaOMezclada_respondeVal001() {
      LocalTime start = LocalTime.of(7, 0);
      LocalTime end = LocalTime.of(14, 0);
      LocalDate date = LocalDate.of(2026, 11, 20);
      List<ScheduleCommand> invalid =
          List.of(
              new ScheduleCommand("once", null, null, start, end, null, null),
              new ScheduleCommand("once", date, WEEKDAYS, start, end, null, null),
              new ScheduleCommand("weekly", null, Set.of(), start, end, null, null),
              new ScheduleCommand("weekly", date, WEEKDAYS, start, end, null, null),
              new ScheduleCommand("monthly", null, WEEKDAYS, start, end, null, null));

      assertThat(invalid)
          .allSatisfy(schedule ->
              assertThat(code(tryCreate(command("Escuela", List.of(sofia), schedule))))
                  .isEqualTo("VAL-001"));
    }

    @Test
    void createDestination_variosHorarios_conservaCadaRecurrencia() {
      ScheduleCommand saturday =
          new ScheduleCommand(
              "once",
              LocalDate.of(2026, 11, 14),
              null,
              LocalTime.of(9, 0),
              LocalTime.of(11, 0),
              null,
              30);

      DestinationView destination =
          tryCreate(command("Natación", List.of(sofia), school(), saturday)).orElseThrow();

      assertThat(destination.schedules())
          .extracting(ScheduleView::recurrenceType)
          .containsExactlyInAnyOrder("weekly", "once");
      assertThat(destination.schedules())
          .filteredOn(schedule -> schedule.recurrenceType().equals("once"))
          .singleElement()
          .satisfies(schedule -> {
            assertThat(schedule.specificDate()).isEqualTo(LocalDate.of(2026, 11, 14));
            assertThat(schedule.daysOfWeek()).isNull();
            assertThat(schedule.toleranceMinutes()).isEqualTo(30);
          });
    }
  }

  @Nested
  @Tag("RF-028")
  class TimeZones {

    /** ETS RF-028: una ventana de 07:00 en America/Mexico_City abre a las 13:00 UTC. */
    @Test
    void createDestination_horarioLocal_calculaLaProximaVentanaEnUtcConLaZonaDelDestino() {
      ScheduleView schedule = create("Escuela", sofia).schedules().getFirst();

      assertThat(schedule.nextWindowStartsAt()).isEqualTo(Instant.parse("2026-11-09T13:00:00Z"));
      assertThat(schedule.nextWindowEndsAt()).isEqualTo(Instant.parse("2026-11-09T20:00:00Z"));
    }

    @Test
    void createDestination_otraZona_desplazaLaVentanaSegunEsaZona() {
      DestinationCommand base = command("Escuela", List.of(sofia), school());
      DestinationView madrid =
          tryCreate(
                  new DestinationCommand(
                      base.name(),
                      base.icon(),
                      null,
                      40.4168,
                      -3.7038,
                      null,
                      "Europe/Madrid",
                      base.childIds(),
                      base.schedules()))
              .orElseThrow();

      // A las 12:00 UTC del lunes ya empezó la ventana de 07:00 en Madrid (06:00 UTC): la siguiente
      // es el martes.
      assertThat(madrid.schedules().getFirst().nextWindowStartsAt())
          .isEqualTo(Instant.parse("2026-11-10T06:00:00Z"));
    }

    @Test
    void createDestination_zonaNoIana_respondeVal001() {
      for (String zone : new String[] {"-06:00", "UTC+6", "Mars/Olympus", "CST"}) {
        DestinationCommand base = command("Escuela", List.of(sofia), school());
        assertThat(
                code(
                    tryCreate(
                        new DestinationCommand(
                            base.name(),
                            base.icon(),
                            null,
                            19.3,
                            -99.1,
                            null,
                            zone,
                            base.childIds(),
                            base.schedules()))))
            .as(zone)
            .isEqualTo("VAL-001");
      }
    }

    @Test
    void scheduleView_fechaUnicaPasadaODestinoPausado_noTieneProximaVentana() {
      ScheduleCommand past =
          new ScheduleCommand(
              "once",
              LocalDate.of(2026, 11, 1),
              null,
              LocalTime.of(9, 0),
              LocalTime.of(11, 0),
              null,
              null);
      assertThat(
              tryCreate(command("Feria", List.of(sofia), past))
                  .orElseThrow()
                  .schedules()
                  .getFirst()
                  .nextWindowStartsAt())
          .isNull();

      DestinationView school = create("Escuela", sofia);
      DestinationView paused =
          service.changeStatus(laura.id(), school.destinationId(), "paused").orElseThrow();
      assertThat(paused.schedules().getFirst().nextWindowStartsAt()).isNull();
    }
  }

  @Nested
  @Tag("RF-025")
  class Management {

    @Test
    void replaceDestination_nuevosDatos_reemplazaHorariosYSubeLaVersion() {
      DestinationView school = create("Escuela", sofia);

      DestinationView replaced =
          service
              .replaceDestination(
                  laura.id(),
                  school.destinationId(),
                  command("Escuela Primaria", List.of(sofia, leo), weekly("08:00", "13:00", null)))
              .orElseThrow();

      assertThat(replaced.name()).isEqualTo("Escuela Primaria");
      assertThat(replaced.configVersion()).isEqualTo(2);
      assertThat(replaced.childIds()).containsExactlyInAnyOrder(sofia.childId(), leo.childId());
      assertThat(replaced.schedules())
          .singleElement()
          .satisfies(
              schedule -> assertThat(schedule.windowStartTime()).isEqualTo(LocalTime.of(8, 0)));
      assertThat(fakes.destinations.byId.get(school.destinationId()).schedules()).hasSize(2);
    }

    @Test
    void changeStatus_pausarYReanudar_cambiaElEstadoYEsIdempotente() {
      DestinationView school = create("Escuela", sofia);

      DestinationView paused =
          service.changeStatus(laura.id(), school.destinationId(), "paused").orElseThrow();
      DestinationView pausedAgain =
          service.changeStatus(laura.id(), school.destinationId(), "PAUSED").orElseThrow();
      DestinationView resumed =
          service.changeStatus(laura.id(), school.destinationId(), "active").orElseThrow();

      assertThat(paused.status()).isEqualTo("paused");
      assertThat(pausedAgain.configVersion()).isEqualTo(paused.configVersion());
      assertThat(resumed.status()).isEqualTo("active");
      assertThat(code(service.changeStatus(laura.id(), school.destinationId(), "archived")))
          .isEqualTo("VAL-001");
    }

    @Test
    void removeDestination_tutor_loQuitaDeLaListaYDeLaConsulta() {
      DestinationView school = create("Escuela", sofia);
      DestinationView home = create("Casa", sofia);

      assertThat(service.removeDestination(laura.id(), school.destinationId()).isSuccess())
          .isTrue();

      assertThat(code(service.getDestination(laura.id(), school.destinationId())))
          .isEqualTo("DST-001");
      assertThat(service.listDestinations(laura.id(), lauraGroup.id()).orElseThrow())
          .extracting(DestinationView::destinationId)
          .containsExactly(home.destinationId());
      assertThat(
              code(
                  service.replaceDestination(
                      laura.id(), school.destinationId(), command("X", List.of(sofia), school()))))
          .isEqualTo("DST-001");
      assertThat(fakes.account.publisher.published)
          .hasAtLeastOneElementOfType(DestinationRemoved.class);
    }

    @Test
    void getDestination_tutorAjenoODestinoInexistente_respondeFam004YDst001() {
      DestinationView school = create("Escuela", sofia);

      assertThat(code(service.getDestination(jorge.id(), school.destinationId())))
          .isEqualTo("FAM-004");
      assertThat(code(service.removeDestination(jorge.id(), school.destinationId())))
          .isEqualTo("FAM-004");
      assertThat(code(service.getDestination(laura.id(), DestinationId.newId())))
          .isEqualTo("DST-001");
      assertThat(code(service.listDestinations(jorge.id(), lauraGroup.id()))).isEqualTo("FAM-004");
    }
  }

  @Nested
  @Tag("RF-026")
  class ActiveLimit {

    private void fillUp(ChildView child) {
      for (int i = 1; i <= 10; i++) {
        create("Destino " + i, child);
      }
    }

    /** El undécimo destino activo responde DST-002. */
    @Test
    void createDestination_undecimoActivo_respondeDst002() {
      fillUp(sofia);

      assertThat(code(tryCreate(command("Once", List.of(sofia), school())))).isEqualTo("DST-002");
      assertThat(tryCreate(command("Once", List.of(leo), school())).isSuccess()).isTrue();
      assertThat(code(tryCreate(command("Ambos", List.of(leo, sofia), school()))))
          .isEqualTo("DST-002");
    }

    @Test
    void limite_destinoPausadoNoCuentaPeroReanudarloSi() {
      fillUp(sofia);
      DestinationId first =
          service
              .listDestinations(laura.id(), lauraGroup.id())
              .orElseThrow()
              .getFirst()
              .destinationId();
      service.changeStatus(laura.id(), first, "paused").orElseThrow();

      assertThat(tryCreate(command("Décimo activo", List.of(sofia), school())).isSuccess())
          .isTrue();
      assertThat(code(service.changeStatus(laura.id(), first, "active"))).isEqualTo("DST-002");
    }

    @Test
    void replaceDestination_agregarUnMenorEnElLimite_respondeDst002PeroConservarloNo() {
      fillUp(sofia);
      DestinationView leoOnly = create("Fútbol", leo);
      DestinationView sofiaFirst =
          service.listDestinations(laura.id(), lauraGroup.id()).orElseThrow().getFirst();

      assertThat(
              code(
                  service.replaceDestination(
                      laura.id(),
                      leoOnly.destinationId(),
                      command("Fútbol", List.of(leo, sofia), school()))))
          .isEqualTo("DST-002");
      assertThat(
              service
                  .replaceDestination(
                      laura.id(),
                      sofiaFirst.destinationId(),
                      command("Renombrado", List.of(sofia), school()))
                  .isSuccess())
          .isTrue();
    }
  }

  @Nested
  @Tag("RF-027")
  class DeviceSync {

    @Test
    void syncStatus_menorSinDispositivo_quedaPendiente() {
      DestinationView school = create("Escuela", sofia);

      assertThat(school.syncStatus())
          .singleElement()
          .satisfies(status -> assertThat(status.isSynced()).isFalse());
    }

    /** ETS RF-027: pendiente hasta que el dispositivo confirma la configVersion. */
    @Test
    void sincronizacion_dispositivoConfirmaLaVersion_pasaDePendienteASincronizado() {
      DeviceId device = pairDevice(sofia);
      DestinationView school = create("Escuela", sofia);
      assertThat(isSynced(school.destinationId(), sofia)).isFalse();

      DeviceGeofences config = service.deviceGeofences(device).orElseThrow();
      assertThat(config.geofences())
          .extracting(DestinationView::destinationId)
          .containsExactly(school.destinationId());
      assertThat(heartbeat(device, config.configVersion()).orElseThrow())
          .isEqualTo(config.configVersion());

      assertThat(isSynced(school.destinationId(), sofia)).isTrue();
    }

    @Test
    void sincronizacion_cambioPosterior_vuelveAPendienteYSoloParaElMenorAfectado() {
      DeviceId sofiaDevice = pairDevice(sofia);
      DeviceId leoDevice = pairDevice(leo);
      DestinationView school = create("Escuela", sofia, leo);
      DestinationView home = create("Casa", sofia);
      heartbeat(sofiaDevice, service.deviceGeofences(sofiaDevice).orElseThrow().configVersion());
      heartbeat(leoDevice, service.deviceGeofences(leoDevice).orElseThrow().configVersion());

      service.changeStatus(laura.id(), home.destinationId(), "paused").orElseThrow();

      assertThat(isSynced(home.destinationId(), sofia)).isFalse();
      assertThat(isSynced(school.destinationId(), sofia)).isTrue();
      assertThat(isSynced(school.destinationId(), leo)).isTrue();
      assertThat(heartbeat(sofiaDevice, 2).orElseThrow())
          .isGreaterThan(2)
          .isEqualTo(service.deviceGeofences(sofiaDevice).orElseThrow().configVersion());
    }

    @Test
    void deviceGeofences_soloDestinosVigilablesDelMenor() {
      DeviceId device = pairDevice(sofia);
      DestinationView school = create("Escuela", sofia);
      DestinationView paused = create("Casa", sofia);
      DestinationView removed = create("Feria", sofia);
      create("Fútbol", leo);
      service.changeStatus(laura.id(), paused.destinationId(), "paused").orElseThrow();
      service.removeDestination(laura.id(), removed.destinationId()).orElseThrow();

      assertThat(service.deviceGeofences(device).orElseThrow().geofences())
          .extracting(DestinationView::destinationId)
          .containsExactly(school.destinationId());
    }

    /**
     * Quitar un menor de un destino también sube su versión: su dispositivo debe retirar la
     * geocerca.
     */
    @Test
    void replaceDestination_menorQuitado_subeSuVersionYPierdeLaGeocerca() {
      DeviceId leoDevice = pairDevice(leo);
      DestinationView school = create("Escuela", sofia, leo);
      int before = service.deviceGeofences(leoDevice).orElseThrow().configVersion();

      service
          .replaceDestination(
              laura.id(), school.destinationId(), command("Escuela", List.of(sofia), school()))
          .orElseThrow();

      DeviceGeofences after = service.deviceGeofences(leoDevice).orElseThrow();
      assertThat(after.configVersion()).isGreaterThan(before);
      assertThat(after.geofences()).isEmpty();
    }

    @Test
    void pairDevice_conDestinosPrevios_entregaLaVersionVigenteDelMenor() {
      create("Escuela", sofia);
      create("Casa", sofia);
      ChildService childService = fakes.childService();
      String code =
          childService.issuePairingCode(laura.id(), sofia.childId()).orElseThrow().pairingCode();

      DeviceCredentials credentials =
          childService
              .pairDevice(
                  new PairDeviceCommand(
                      code, "motorola", "g54", "14", "1.0.0", null, true, "10.0.0.9"))
              .orElseThrow();

      assertThat(credentials.geofenceConfigVersion())
          .isEqualTo(fakes.geofenceSync.currentChildVersion(sofia.childId()))
          .isEqualTo(2);
    }

    @Test
    void dispositivoDesvinculado_geocercasYLatidoRespondenDev002() {
      DeviceId device = pairDevice(sofia);
      fakes.childService().unpairDevice(laura.id(), sofia.childId()).orElseThrow();

      assertThat(code(service.deviceGeofences(device))).isEqualTo("DEV-002");
      assertThat(code(heartbeat(device, 1))).isEqualTo("DEV-002");
      assertThat(code(service.deviceGeofences(DeviceId.newId()))).isEqualTo("DEV-002");
    }

    @Test
    void reportStatus_datosInvalidos_respondeVal001() {
      DeviceId device = pairDevice(sofia);

      assertThat(
              code(
                  fakes
                      .deviceService()
                      .reportStatus(
                          device, new DeviceStatusCommand("sometimes", true, true, 50, 0))))
          .isEqualTo("VAL-001");
      assertThat(
              code(
                  fakes
                      .deviceService()
                      .reportStatus(device, new DeviceStatusCommand("always", true, true, 101, 0))))
          .isEqualTo("VAL-001");
      assertThat(
              code(
                  fakes
                      .deviceService()
                      .reportStatus(device, new DeviceStatusCommand("always", true, true, 50, -1))))
          .isEqualTo("VAL-001");
    }

    @Test
    void reportStatus_latido_actualizaPermisosBateriaYUltimaConexion() {
      DeviceId device = pairDevice(sofia);
      fakes.account.clock.advance(Duration.ofMinutes(5));

      fakes
          .deviceService()
          .reportStatus(device, new DeviceStatusCommand("while_in_use", false, true, 12, 0))
          .orElseThrow();

      var stored = fakes.devices.byId.get(device);
      assertThat(stored.locationPermission().name()).isEqualTo("WHILE_IN_USE");
      assertThat(stored.batteryLevel())
          .hasValueSatisfying(level -> assertThat(level.percent()).isEqualTo(12));
      assertThat(stored.lastSeenAt()).contains(fakes.account.clock.instant());
    }
  }
}
