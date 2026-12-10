package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.DeviceEventBatchResult;
import mx.saferoute.application.dto.DeviceEventCommand;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DeviceEventOutcome;
import mx.saferoute.application.port.DeviceEventRecord;
import mx.saferoute.application.port.DeviceEventStore;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.SafetyEventRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.device.BatteryLevel;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.device.DeviceLocationPermissionRevoked;
import mx.saferoute.domain.model.event.DedupKey;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.session.ArrivalOverdue;
import mx.saferoute.domain.model.session.ArrivalRecorded;
import mx.saferoute.domain.model.session.DepartureRecorded;
import mx.saferoute.domain.model.session.DeviceOfflineDetected;
import mx.saferoute.domain.model.session.DeviceReconnected;
import mx.saferoute.domain.model.session.ReturnRecorded;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import mx.saferoute.domain.rule.GeofenceEvaluator;
import mx.saferoute.domain.rule.GeofencePosition;
import mx.saferoute.domain.rule.PositionDecision;
import mx.saferoute.domain.rule.SessionPositionEvaluator;
import org.jspecify.annotations.Nullable;

/**
 * Eventos de seguridad de la vigilancia (SDD §8): llegada (RF-030, RF-031), salida (RF-032),
 * reingreso (RF-033), no llegada (RF-034, RF-035) y estado del dispositivo: permiso revocado
 * (RF-040), sin conexión y reconexión (RF-041) y batería baja (RF-042). Cada evento nuevo se
 * notifica a los tutores en la misma transacción (RF-039).
 *
 * <p>Los eventos del dispositivo ({@code GEOFENCE_DWELL}, {@code GEOFENCE_EXIT}) se validan con las
 * reglas del SDD §8.2 y la geometría de {@code GeofenceEvaluator}; el cambio de estado lo aplica el
 * agregado {@code WatchSession}, que consulta {@code WatchSessionStateMachine}: una transición no
 * permitida deja el evento solo en el historial. Cada hecho se registra una sola vez gracias a su
 * clave de deduplicación, y cada menor se procesa con su bloqueo, de modo que una llegada y un
 * plazo de no llegada nunca compiten.
 */
public final class SafetyEventService {

  static final String GEOFENCE_DWELL = "GEOFENCE_DWELL";
  static final String GEOFENCE_EXIT = "GEOFENCE_EXIT";
  private static final Set<String> DEVICE_EVENT_TYPES =
      Set.of(
          GEOFENCE_DWELL,
          GEOFENCE_EXIT,
          "PERMISSION_CHANGED",
          "BATTERY_LOW",
          "GEOFENCE_NOT_AVAILABLE");

  /**
   * Antigüedad máxima de un evento encolado sin conexión. Más allá, el evento no puede afectar una
   * sesión y su partición mensual podría no existir.
   */
  static final Duration MAX_EVENT_AGE = Duration.ofDays(7);

  private final DeviceRepository devices;
  private final NotificationService notifications;
  private final DestinationRepository destinations;
  private final WatchSessionRepository sessions;
  private final SafetyEventRepository safetyEvents;
  private final DeviceEventStore deviceEvents;
  private final ChildLock childLock;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;
  private final VigilanceSettings settings;

  public SafetyEventService(
      DeviceRepository devices,
      DestinationRepository destinations,
      WatchSessionRepository sessions,
      SafetyEventRepository safetyEvents,
      DeviceEventStore deviceEvents,
      ChildLock childLock,
      NotificationService notifications,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock,
      VigilanceSettings settings) {
    this.devices = Objects.requireNonNull(devices, "devices");
    this.destinations = Objects.requireNonNull(destinations, "destinations");
    this.sessions = Objects.requireNonNull(sessions, "sessions");
    this.safetyEvents = Objects.requireNonNull(safetyEvents, "safetyEvents");
    this.deviceEvents = Objects.requireNonNull(deviceEvents, "deviceEvents");
    this.childLock = Objects.requireNonNull(childLock, "childLock");
    this.notifications = Objects.requireNonNull(notifications, "notifications");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.settings = Objects.requireNonNull(settings, "settings");
  }

  // -------------------------------------------------------------------------------------------
  // POST /device/events: llegada, salida y reingreso
  // -------------------------------------------------------------------------------------------

  /**
   * Registra un lote de eventos del dispositivo y aplica cada uno a su sesión en su propia
   * transacción. Un evento ya recibido se devuelve en {@code duplicates} sin crear filas (RF-037);
   * uno inválido, en {@code rejected} con su código. Un dispositivo desvinculado responde {@code
   * DEV-002} para todo el lote.
   */
  public Result<DeviceEventBatchResult> registerDeviceEvents(
      DeviceId deviceId, List<DeviceEventCommand> commands) {
    Instant receivedAt = clock.instant();
    List<DomainEvent> contactEvents = new ArrayList<>();
    Optional<ChildId> childId =
        unitOfWork.inTransaction(() -> {
          Optional<Device> device = devices.findById(deviceId).filter(Device::isActive);
          device.ifPresent(active -> {
            active.markSeen(receivedAt);
            devices.save(active);
            contactEvents.addAll(recordDeviceContact(active.childId(), receivedAt));
          });
          return device.map(Device::childId);
        });
    if (childId.isEmpty()) {
      return Result.failure(Errors.Device.NOT_PAIRED);
    }
    publish(contactEvents);
    List<UUID> accepted = new ArrayList<>();
    List<UUID> duplicates = new ArrayList<>();
    List<DeviceEventBatchResult.Rejected> rejected = new ArrayList<>();
    for (DeviceEventCommand command : commands) {
      Result<DeviceEventRecord> record = toRecord(deviceId, command, receivedAt);
      if (record.isFailure()) {
        rejected.add(new DeviceEventBatchResult.Rejected(command.eventId(), record.error().code()));
        continue;
      }
      List<DomainEvent> events = new ArrayList<>();
      boolean isNew =
          unitOfWork.inTransaction(() -> {
            DeviceEventRecord event = record.orElseThrow();
            if (!deviceEvents.insertIfAbsent(event)) {
              return false;
            }
            DeviceEventOutcome outcome = apply(childId.get(), event, events);
            deviceEvents.markProcessed(event.eventId(), event.occurredAt(), outcome);
            return true;
          });
      (isNew ? accepted : duplicates).add(command.eventId());
      publish(events);
    }
    return Result.success(new DeviceEventBatchResult(accepted, duplicates, rejected));
  }

  // -------------------------------------------------------------------------------------------
  // Tarea arrival-deadline: no llegada
  // -------------------------------------------------------------------------------------------

  /**
   * Plazo de llegada vencido (hora esperada + tolerancia, RF-034). Solo actúa si la sesión sigue en
   * {@code awaiting}; si no, la tarea es obsoleta. Antes de alertar comprueba la última lectura del
   * menor (RF-035): si es reciente, precisa y dentro del destino, registra la llegada en lugar de
   * la alerta. Si no, la sesión pasa a {@code overdue} y se registra {@code NO_ARRIVAL} con la
   * última ubicación conocida.
   */
  public Result<Void> handleArrivalDeadline(WatchSessionId watchSessionId) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Optional<ChildId> childId = sessions.findChildId(watchSessionId);
          if (childId.isEmpty()) {
            return Result.ok();
          }
          childLock.lock(childId.get());
          WatchSession session = sessions.findById(watchSessionId).orElseThrow();
          if (session.status() != WatchSessionStatus.AWAITING) {
            return Result.ok();
          }
          Optional<Destination> destination = destinations.findById(session.destinationId());
          if (destination.isEmpty()) {
            return Result.ok();
          }
          Instant now = clock.instant();
          Optional<LocationFix> lastKnown = deviceEvents.latestLocation(childId.get());
          Result<Void> applied;
          if (isConfirmedInside(session, destination.get(), lastKnown, now)) {
            LocationFix fix = lastKnown.orElseThrow();
            Instant arrivalAt =
                fix.capturedAt().isBefore(session.window().startsAt())
                    ? session.window().startsAt()
                    : fix.capturedAt();
            applied = session.recordArrival(arrivalAt, DetectedBy.ARRIVAL_DEADLINE, fix);
          } else {
            applied = session.markArrivalOverdue(now, lastKnown.orElse(null));
          }
          if (applied.isFailure()) {
            return applied;
          }
          sessions.save(session);
          recordSafetyEvents(session, null, events);
          return Result.ok();
        });
    if (result.isSuccess()) {
      publish(events);
    }
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Aplicación de un evento del dispositivo
  // -------------------------------------------------------------------------------------------

  /** Reglas del SDD §8.2 en orden; la primera que no se cumple deja el evento en el historial. */
  private DeviceEventOutcome apply(
      ChildId childId, DeviceEventRecord event, List<DomainEvent> events) {
    boolean isDwell = GEOFENCE_DWELL.equals(event.type());
    if (!isDwell && !GEOFENCE_EXIT.equals(event.type())) {
      return DeviceEventOutcome.PENDING;
    }
    // Regla 1: destino vigilable y asignado al menor.
    Optional<Destination> destination =
        Optional.ofNullable(event.destinationId())
            .flatMap(destinations::findById)
            .filter(Destination::isWatchable)
            .filter(candidate -> candidate.isAssignedTo(childId));
    if (destination.isEmpty()) {
      return DeviceEventOutcome.IGNORED;
    }
    childLock.lock(childId);
    // Regla 3: sesión abierta cuya ventana contiene la hora (ya corregida, regla 2).
    Optional<WatchSession> found =
        sessions
            .findContaining(childId, destination.get().id(), event.effectiveOccurredAt())
            .filter(session -> session.status().isOpen());
    if (found.isEmpty()) {
      return DeviceEventOutcome.IGNORED;
    }
    WatchSession session = found.get();
    LocationFix fix = Objects.requireNonNull(event.location());
    Result<Void> applied =
        isDwell
            ? applyDwell(session, destination.get(), fix, event.effectiveOccurredAt())
            : applyExit(session, destination.get(), fix, event.effectiveOccurredAt());
    if (applied.isFailure()) {
      return DeviceEventOutcome.IGNORED;
    }
    sessions.save(session);
    recordSafetyEvents(session, event.eventId(), events);
    return DeviceEventOutcome.PROCESSED;
  }

  /**
   * Permanencia en la geocerca: llegada desde {@code awaiting} u {@code overdue} (tardía),
   * reingreso desde {@code away} y, con el menor ya presente, sin efecto (RF-031). Reglas 5 y 6:
   * una lectura imprecisa o fuera del círculo no decide; la confirmación con ubicación fresca (SDD
   * §8.3) queda para el ciclo de verificación.
   */
  private Result<Void> applyDwell(
      WatchSession session, Destination destination, LocationFix fix, Instant occurredAt) {
    PositionDecision decision =
        SessionPositionEvaluator.evaluate(session, destination, fix, occurredAt, settings);
    return switch (decision) {
      case REGISTER_ARRIVAL -> session.recordArrival(occurredAt, DetectedBy.GEOFENCE_DWELL, fix);
      case REGISTER_RETURN -> session.recordReturn(occurredAt, DetectedBy.GEOFENCE_DWELL, fix);
      case CONFIRMED_INSIDE -> {
        session.clearSuspectedDeparture();
        yield Result.ok();
      }
      default -> Result.failure(Errors.Session.TRANSITION_NOT_ALLOWED);
    };
  }

  /**
   * Salida confirmada por el dispositivo tras 3 minutos fuera (RF-032, SDD §5.5): se registra si el
   * menor estaba presente y la lectura está fuera del radio más 50 m de histéresis. Una lectura
   * ambigua no cuenta como salida.
   */
  private Result<Void> applyExit(
      WatchSession session, Destination destination, LocationFix fix, Instant occurredAt) {
    if (session.status() == WatchSessionStatus.AWAY) {
      return Result.ok();
    }
    GeofencePosition position =
        GeofenceEvaluator.classify(destination.center(), destination.radius().meters(), fix);
    if (position != GeofencePosition.OUTSIDE) {
      return Result.failure(Errors.Session.TRANSITION_NOT_ALLOWED);
    }
    return session.recordDeparture(occurredAt, DetectedBy.GEOFENCE_EXIT, fix);
  }

  private boolean isConfirmedInside(
      WatchSession session, Destination destination, Optional<LocationFix> lastKnown, Instant now) {
    return lastKnown
        .filter(fix -> SessionPositionEvaluator.isReusable(fix, now, settings))
        .map(fix ->
            SessionPositionEvaluator.evaluate(session, destination, fix, now, settings)
                == PositionDecision.REGISTER_ARRIVAL)
        .orElse(false);
  }

  /**
   * Convierte los hechos que emitió la sesión en eventos de seguridad. La llegada y la no llegada
   * ocurren a lo sumo una vez por sesión; la salida y el reingreso pueden repetirse y se
   * identifican por el evento del dispositivo que los originó.
   */
  private void recordSafetyEvents(
      WatchSession session, @Nullable UUID sourceEventId, List<DomainEvent> events) {
    for (DomainEvent fact : session.pullDomainEvents()) {
      SafetyEvent safetyEvent =
          switch (fact) {
            case ArrivalRecorded arrival -> {
              SafetyEventType type =
                  arrival.isLate() ? SafetyEventType.LATE_ARRIVAL : SafetyEventType.ARRIVAL;
              yield SafetyEvent.record(
                  type,
                  arrival.childId(),
                  arrival.watchSessionId(),
                  arrival.destinationId(),
                  arrival.occurredAt(),
                  arrival.location(),
                  arrival.detectedBy(),
                  DedupKey.oncePerSession(type, arrival.watchSessionId()));
            }
            case DepartureRecorded departure ->
                SafetyEvent.record(
                    SafetyEventType.DEPARTURE,
                    departure.childId(),
                    departure.watchSessionId(),
                    departure.destinationId(),
                    departure.occurredAt(),
                    departure.location(),
                    departure.detectedBy(),
                    repeatable(
                        SafetyEventType.DEPARTURE,
                        departure.watchSessionId(),
                        departure.occurredAt(),
                        sourceEventId));
            case ReturnRecorded reentry ->
                SafetyEvent.record(
                    SafetyEventType.RETURN,
                    reentry.childId(),
                    reentry.watchSessionId(),
                    reentry.destinationId(),
                    reentry.occurredAt(),
                    reentry.location(),
                    reentry.detectedBy(),
                    repeatable(
                        SafetyEventType.RETURN,
                        reentry.watchSessionId(),
                        reentry.occurredAt(),
                        sourceEventId));
            case ArrivalOverdue overdue ->
                SafetyEvent.record(
                    SafetyEventType.NO_ARRIVAL,
                    overdue.childId(),
                    overdue.watchSessionId(),
                    overdue.destinationId(),
                    overdue.occurredAt(),
                    overdue.lastKnownLocation(),
                    DetectedBy.ARRIVAL_DEADLINE,
                    DedupKey.oncePerSession(SafetyEventType.NO_ARRIVAL, overdue.watchSessionId()));
            case DeviceOfflineDetected offline ->
                SafetyEvent.record(
                    SafetyEventType.DEVICE_OFFLINE,
                    offline.childId(),
                    offline.watchSessionId(),
                    session.destinationId(),
                    offline.occurredAt(),
                    null,
                    DetectedBy.VERIFICATION,
                    DedupKey.oncePerSession(
                        SafetyEventType.DEVICE_OFFLINE, offline.watchSessionId()));
            case DeviceReconnected reconnected ->
                SafetyEvent.record(
                    SafetyEventType.DEVICE_RECONNECTED,
                    reconnected.childId(),
                    reconnected.watchSessionId(),
                    session.destinationId(),
                    reconnected.occurredAt(),
                    null,
                    DetectedBy.DEVICE_REPORT,
                    repeatable(
                        SafetyEventType.DEVICE_RECONNECTED,
                        reconnected.watchSessionId(),
                        reconnected.occurredAt(),
                        null));
            default -> null;
          };
      events.add(fact);
      if (safetyEvent != null) {
        record(safetyEvent, events);
      }
    }
  }

  /** Guarda el evento si es nuevo y crea sus notificaciones en la misma transacción (RF-039). */
  private void record(SafetyEvent safetyEvent, List<DomainEvent> events) {
    if (safetyEvents.insertIfAbsent(safetyEvent)) {
      events.addAll(safetyEvent.pullDomainEvents());
      notifications.notify(safetyEvent);
    }
  }

  // -------------------------------------------------------------------------------------------
  // RF-040 a RF-042: estado del dispositivo
  // -------------------------------------------------------------------------------------------

  /**
   * Alertas derivadas de un latido, en la transacción del latido. Permiso de ubicación revocado o
   * reducido (RF-040): siempre. Batería por debajo del 15 % (RF-042): solo con una ventana abierta
   * y como máximo una vez por ventana. El latido cuenta además como contacto del dispositivo
   * (reconexión tras una alerta de sin conexión, RF-041).
   */
  public List<DomainEvent> recordDeviceStatus(
      Device device, List<DomainEvent> deviceFacts, Instant now) {
    return unitOfWork.inTransaction(() -> {
      List<DomainEvent> events = new ArrayList<>(deviceFacts);
      childLock.lock(device.childId());
      List<WatchSession> open = sessions.findOpenByChild(device.childId());
      Optional<WatchSession> current = open.stream().findFirst();
      for (DomainEvent fact : deviceFacts) {
        if (fact instanceof DeviceLocationPermissionRevoked revoked) {
          record(
              SafetyEvent.record(
                  SafetyEventType.PERMISSION_REVOKED,
                  revoked.childId(),
                  current.map(WatchSession::id).orElse(null),
                  current.map(WatchSession::destinationId).orElse(null),
                  revoked.occurredAt(),
                  null,
                  DetectedBy.DEVICE_REPORT,
                  new DedupKey(
                      SafetyEventType.PERMISSION_REVOKED.name()
                          + ":"
                          + revoked.deviceId().value()
                          + ":"
                          + revoked.occurredAt())),
              events);
        }
      }
      boolean isBatteryLow = device.batteryLevel().map(BatteryLevel::isLow).orElse(false);
      if (isBatteryLow && current.isPresent()) {
        record(
            SafetyEvent.record(
                SafetyEventType.BATTERY_LOW,
                device.childId(),
                current.get().id(),
                current.get().destinationId(),
                now,
                null,
                DetectedBy.DEVICE_REPORT,
                DedupKey.oncePerSession(SafetyEventType.BATTERY_LOW, current.get().id())),
            events);
      }
      events.addAll(recordDeviceContact(device.childId(), now));
      return events;
    });
  }

  /**
   * Tarea device-silence-check (RF-041): en cada sesión abierta cuyo dispositivo no reporta desde
   * hace más de 30 minutos dentro de la ventana, registra {@code DEVICE_OFFLINE} una sola vez por
   * sesión. Sin dispositivo vinculado cuenta como silencio. Devuelve cuántas alertas emitió.
   */
  public int detectSilentDevices() {
    List<DomainEvent> events = new ArrayList<>();
    int alerted =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          int count = 0;
          for (WatchSession session : sessions.findOpen()) {
            childLock.lock(session.childId());
            Instant lastSeen =
                devices
                    .findActiveByChild(session.childId())
                    .flatMap(Device::lastSeenAt)
                    .orElse(null);
            if (session.detectDeviceSilence(now, lastSeen, settings)) {
              sessions.save(session);
              recordSafetyEvents(session, null, events);
              count++;
            }
          }
          return count;
        });
    publish(events);
    return alerted;
  }

  /**
   * El dispositivo volvió a reportar: cada sesión abierta del menor con la alerta de sin conexión
   * emitida registra {@code DEVICE_RECONNECTED}. Se llama dentro de una transacción.
   */
  private List<DomainEvent> recordDeviceContact(ChildId childId, Instant now) {
    List<DomainEvent> events = new ArrayList<>();
    List<WatchSession> offline =
        sessions.findOpenByChild(childId).stream().filter(WatchSession::isOfflineAlerted).toList();
    if (offline.isEmpty()) {
      return events;
    }
    childLock.lock(childId);
    for (WatchSession session : offline) {
      session.recordDeviceReconnected(now);
      sessions.save(session);
      recordSafetyEvents(session, null, events);
    }
    return events;
  }

  /**
   * Clave de un hecho repetible: el evento del dispositivo que lo originó. Sin origen (vía
   * servidor) se usan la sesión y la hora, que también identifican el hecho.
   */
  private static DedupKey repeatable(
      SafetyEventType type,
      WatchSessionId watchSessionId,
      Instant occurredAt,
      @Nullable UUID sourceEventId) {
    return sourceEventId != null
        ? DedupKey.perSource(type, sourceEventId)
        : new DedupKey(type.name() + ":" + watchSessionId.value() + ":" + occurredAt);
  }

  // -------------------------------------------------------------------------------------------
  // Validación del evento recibido
  // -------------------------------------------------------------------------------------------

  private Result<DeviceEventRecord> toRecord(
      DeviceId deviceId, DeviceEventCommand command, Instant receivedAt) {
    String type = command.type() == null ? null : command.type().strip().toUpperCase(Locale.ROOT);
    if (type == null || !DEVICE_EVENT_TYPES.contains(type)) {
      return invalid("Tipo de evento no reconocido");
    }
    Instant occurredAt = command.occurredAt();
    if (occurredAt == null) {
      return invalid("Falta la hora del evento");
    }
    if (occurredAt.isBefore(receivedAt.minus(MAX_EVENT_AGE))) {
      return invalid("Evento con más de " + MAX_EVENT_AGE.toDays() + " días de antigüedad");
    }
    boolean isGeofence = GEOFENCE_DWELL.equals(type) || GEOFENCE_EXIT.equals(type);
    if (isGeofence && command.destinationId() == null) {
      return invalid("Un evento de geocerca requiere el destino");
    }
    Result<Optional<LocationFix>> location = location(command, occurredAt);
    if (location.isFailure()) {
      return Result.failure(location.error());
    }
    if (isGeofence && location.orElseThrow().isEmpty()) {
      return invalid("Un evento de geocerca requiere la ubicación del disparo");
    }
    Instant effective = settings.effectiveOccurredAt(occurredAt, receivedAt);
    LocationFix fix = location.orElseThrow().orElse(null);
    return Result.success(
        new DeviceEventRecord(
            command.eventId(),
            deviceId,
            type,
            command.destinationId() == null
                ? null
                : existingDestination(new DestinationId(command.destinationId())),
            occurredAt,
            effective,
            receivedAt,
            fix == null
                ? null
                : new LocationFix(fix.point(), fix.accuracyMeters(), effective, fix.isMock())));
  }

  /** Un destino inexistente no se guarda: la columna tiene clave foránea. */
  private @Nullable DestinationId existingDestination(DestinationId destinationId) {
    return unitOfWork.inTransaction(
        () -> destinations.findById(destinationId).isPresent() ? destinationId : null);
  }

  private static Result<Optional<LocationFix>> location(
      DeviceEventCommand command, Instant occurredAt) {
    Double latitude = command.latitude();
    Double longitude = command.longitude();
    Double accuracy = command.accuracyMeters();
    if (latitude == null && longitude == null && accuracy == null) {
      return Result.success(Optional.empty());
    }
    if (latitude == null || longitude == null || accuracy == null) {
      return invalid("La ubicación requiere latitud, longitud y precisión");
    }
    if (accuracy.isNaN() || accuracy < 0) {
      return invalid("Precisión inválida");
    }
    Result<GeoPoint> point = GeoPoint.of(latitude, longitude);
    if (point.isFailure()) {
      return Result.failure(point.error());
    }
    return Result.success(
        Optional.of(new LocationFix(point.orElseThrow(), accuracy, occurredAt, command.isMock())));
  }

  private static <T> Result<T> invalid(String description) {
    return Result.failure(Errors.Validation.INVALID_INPUT.withDescription(description));
  }

  /**
   * Para {@code VerificationService}: convierte los hechos de la sesión en eventos de seguridad y
   * los notifica, igual que con un evento del dispositivo. {@code sourceId} identifica la lectura.
   */
  void recordFromVerification(WatchSession session, UUID sourceId, List<DomainEvent> events) {
    recordSafetyEvents(session, sourceId, events);
  }

  void publishAfterCommit(List<DomainEvent> events) {
    publish(events);
  }

  private void publish(List<DomainEvent> events) {
    if (!events.isEmpty()) {
      eventPublisher.publish(List.copyOf(events));
    }
  }
}
