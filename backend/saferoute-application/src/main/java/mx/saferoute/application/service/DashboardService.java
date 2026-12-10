package mx.saferoute.application.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mx.saferoute.application.dto.DashboardView;
import mx.saferoute.application.dto.DashboardView.ChildCard;
import mx.saferoute.application.dto.DashboardView.ChildStatus;
import mx.saferoute.application.dto.DashboardView.DeviceStatus;
import mx.saferoute.application.dto.StatisticsBucket;
import mx.saferoute.application.dto.StatisticsView;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.SafetyEventQueries;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.application.validation.TimeZones;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.device.BatteryLevel;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.session.WatchSession;
import org.jspecify.annotations.Nullable;

/**
 * Panel del grupo (pantalla Inicio): estado de cada menor y de su dispositivo (RF-043), resumen de
 * eventos del día y estadísticas por día, semana o mes (RF-055). Las estadísticas solo cuentan los
 * eventos vigentes (30 días, RNF-PRI-03): los periodos que empiezan antes de la retención están
 * incompletos y la respuesta indica desde cuándo hay datos.
 */
public final class DashboardService {

  static final String DEFAULT_TIME_ZONE = "UTC";

  private final FamilyGroupRepository familyGroups;
  private final ChildRepository children;
  private final DeviceRepository devices;
  private final WatchSessionRepository sessions;
  private final SafetyEventQueries queries;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public DashboardService(
      FamilyGroupRepository familyGroups,
      ChildRepository children,
      DeviceRepository devices,
      WatchSessionRepository sessions,
      SafetyEventQueries queries,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.children = Objects.requireNonNull(children, "children");
    this.devices = Objects.requireNonNull(devices, "devices");
    this.sessions = Objects.requireNonNull(sessions, "sessions");
    this.queries = Objects.requireNonNull(queries, "queries");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Tarjetas de los menores y eventos del día en la zona del tutor (la de su teléfono; UTC si no la
   * envía).
   */
  public Result<DashboardView> dashboard(
      GuardianId guardianId, FamilyGroupId familyGroupId, @Nullable String timeZone) {
    Result<ZoneId> zone = zone(timeZone);
    if (zone.isFailure()) {
      return Result.failure(zone.error());
    }
    return unitOfWork.inTransaction(() -> {
      Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
      if (group.isFailure()) {
        return Result.failure(group.error());
      }
      Instant now = clock.instant();
      List<Child> members = children.findByFamilyGroup(familyGroupId);
      List<ChildCard> cards = members.stream().map(child -> card(child, now)).toList();
      LocalDate today = now.atZone(zone.orElseThrow()).toLocalDate();
      Instant startOfDay = today.atStartOfDay(zone.orElseThrow()).toInstant();
      Instant startOfTomorrow = today.plusDays(1).atStartOfDay(zone.orElseThrow()).toInstant();
      List<ChildId> childIds = members.stream().map(Child::id).toList();
      return Result.success(
          new DashboardView(
              today,
              zone.orElseThrow(),
              cards,
              childIds.isEmpty()
                  ? Map.of()
                  : queries.countByType(childIds, startOfDay, startOfTomorrow)));
    });
  }

  /**
   * Conteos por periodo de los últimos 30 días, con todos los periodos presentes aunque no tengan
   * eventos (para graficar sin huecos). Filtros opcionales por menor y destino.
   */
  public Result<StatisticsView> statistics(
      GuardianId guardianId,
      FamilyGroupId familyGroupId,
      @Nullable String period,
      @Nullable String timeZone,
      @Nullable UUID childId,
      @Nullable UUID destinationId) {
    Result<StatisticsBucket.Period> parsedPeriod = period(period);
    if (parsedPeriod.isFailure()) {
      return Result.failure(parsedPeriod.error());
    }
    Result<ZoneId> zone = zone(timeZone);
    if (zone.isFailure()) {
      return Result.failure(zone.error());
    }
    return unitOfWork.inTransaction(() -> {
      Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
      if (group.isFailure()) {
        return Result.failure(group.error());
      }
      List<ChildId> scope;
      if (childId == null) {
        scope = children.findByFamilyGroup(familyGroupId).stream().map(Child::id).toList();
      } else {
        Optional<Child> child =
            children
                .findById(new ChildId(childId))
                .filter(found -> found.familyGroupId().equals(familyGroupId));
        if (child.isEmpty()) {
          return Result.failure(Errors.Child.NOT_FOUND);
        }
        scope = List.of(child.get().id());
      }
      Instant now = clock.instant();
      Instant availableFrom = now.minus(HistoryService.RETENTION);
      List<StatisticsBucket> counted =
          scope.isEmpty()
              ? List.of()
              : queries.countByPeriod(
                  scope,
                  destinationId == null ? null : new DestinationId(destinationId),
                  parsedPeriod.orElseThrow(),
                  zone.orElseThrow(),
                  availableFrom,
                  now);
      return Result.success(
          new StatisticsView(
              parsedPeriod.orElseThrow(),
              zone.orElseThrow(),
              availableFrom,
              fill(counted, parsedPeriod.orElseThrow(), zone.orElseThrow(), availableFrom, now)));
    });
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  /**
   * Estado del menor: primero lo que requiere atención. Sin conexión, después no llegada, fuera del
   * destino, en camino y en el destino; sin sesión abierta, sin ventana.
   */
  private ChildCard card(Child child, Instant now) {
    List<WatchSession> open = sessions.findOpenByChild(child.id());
    Optional<WatchSession> current =
        open.stream().min(Comparator.comparingInt(DashboardService::attentionRank));
    ChildStatus status = current.map(DashboardService::status).orElse(ChildStatus.NO_WINDOW);
    Optional<WatchSession> next = sessions.findNextScheduledByChild(child.id(), now);
    return new ChildCard(
        child.id(),
        child.displayName().value(),
        status,
        current.map(WatchSession::destinationId).orElse(null),
        next.map(WatchSession::destinationId).orElse(null),
        next.map(session -> session.window().startsAt()).orElse(null),
        devices.findActiveByChild(child.id()).map(DashboardService::deviceStatus).orElse(null));
  }

  private static int attentionRank(WatchSession session) {
    return session.isOfflineAlerted()
        ? 0
        : switch (session.status()) {
          case OVERDUE -> 1;
          case AWAY -> 2;
          case AWAITING -> 3;
          default -> 4;
        };
  }

  private static ChildStatus status(WatchSession session) {
    if (session.isOfflineAlerted()) {
      return ChildStatus.OFFLINE;
    }
    return switch (session.status()) {
      case PRESENT -> ChildStatus.AT_DESTINATION;
      case AWAY -> ChildStatus.AWAY;
      case OVERDUE -> ChildStatus.OVERDUE;
      case AWAITING -> ChildStatus.ON_THE_WAY;
      default -> ChildStatus.NO_WINDOW;
    };
  }

  private static DeviceStatus deviceStatus(Device device) {
    return new DeviceStatus(
        device.locationPermission().name().toLowerCase(Locale.ROOT),
        device.isPreciseLocation(),
        device.isBatteryOptimizationExempt(),
        device.pairingStatus().name().toLowerCase(Locale.ROOT),
        device.batteryLevel().map(BatteryLevel::percent).orElse(null),
        device.lastSeenAt().orElse(null));
  }

  /** Periodos desde el que contiene el inicio de la retención hasta el actual, sin huecos. */
  static List<StatisticsBucket> fill(
      List<StatisticsBucket> counted,
      StatisticsBucket.Period period,
      ZoneId zone,
      Instant from,
      Instant to) {
    Map<LocalDate, StatisticsBucket> byStart =
        counted.stream()
            .collect(Collectors.toMap(StatisticsBucket::periodStart, Function.identity()));
    List<StatisticsBucket> buckets = new ArrayList<>();
    LocalDate last = periodStart(to.atZone(zone).toLocalDate(), period);
    for (LocalDate start = periodStart(from.atZone(zone).toLocalDate(), period);
        !start.isAfter(last);
        start = next(start, period)) {
      buckets.add(byStart.getOrDefault(start, new StatisticsBucket(start, Map.of())));
    }
    return buckets;
  }

  static LocalDate periodStart(LocalDate date, StatisticsBucket.Period period) {
    return switch (period) {
      case DAY -> date;
      case WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
      case MONTH -> date.withDayOfMonth(1);
    };
  }

  private static LocalDate next(LocalDate start, StatisticsBucket.Period period) {
    return switch (period) {
      case DAY -> start.plusDays(1);
      case WEEK -> start.plusWeeks(1);
      case MONTH -> start.plusMonths(1);
    };
  }

  private Result<FamilyGroup> memberGroup(GuardianId guardianId, FamilyGroupId familyGroupId) {
    Optional<FamilyGroup> group = familyGroups.findById(familyGroupId);
    if (group.isEmpty()) {
      return Result.failure(Errors.Family.NOT_FOUND);
    }
    return group.get().requireMember(guardianId).map(ignored -> group.get());
  }

  private static Result<ZoneId> zone(@Nullable String timeZone) {
    return TimeZones.parse(timeZone == null || timeZone.isBlank() ? DEFAULT_TIME_ZONE : timeZone)
        .map(Result::success)
        .orElseGet(() ->
            Result.failure(
                Errors.Validation.INVALID_INPUT.withDescription(
                    "Zona horaria no reconocida; se espera un identificador IANA")));
  }

  private static Result<StatisticsBucket.Period> period(@Nullable String period) {
    if (period == null) {
      return Result.success(StatisticsBucket.Period.DAY);
    }
    try {
      return Result.success(StatisticsBucket.Period.valueOf(period.toUpperCase(Locale.ROOT)));
    } catch (IllegalArgumentException e) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("El periodo debe ser day, week o month"));
    }
  }
}
