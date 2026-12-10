package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.dto.DeviceLocationCommand;
import mx.saferoute.application.dto.VerificationOutcome;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DeviceEventStore;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.LocationRequestStore;
import mx.saferoute.application.port.LocationSampleStore;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushSender;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.VerificationTaskScheduler;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.session.VerificationFailureOutcome;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.domain.rule.PositionDecision;
import mx.saferoute.domain.rule.SessionPositionEvaluator;

/**
 * Verificación cada 20 minutos durante una ventana activa (RF-044, SDD §9): la red de seguridad del
 * servidor para llegadas, salidas y reingresos que las geocercas no reportaron.
 *
 * <ul>
 *   <li>{@link #handleVerificationDue}: reutiliza una lectura de menos de 5 minutos con precisión ≤
 *       150 m o pide una al dispositivo por FCM y programa {@code verification-timeout}.
 *   <li>{@link #recordDeviceLocation}: POST /device/locations; evalúa la lectura en cada sesión
 *       abierta del menor y cierra el ciclo pendiente.
 *   <li>{@link #handleVerificationTimeout}: sin respuesta, reintenta a los 10 minutos o, con más de
 *       30 minutos sin contacto, alerta una vez por sesión (RF-041).
 *   <li>{@link #handleDepartureConfirmation}: confirma una salida sospechada a los 3 minutos con
 *       una lectura nueva (RF-032).
 * </ul>
 *
 * <p>Cada cambio de estado lo aplica el agregado {@code WatchSession} con su máquina de estados;
 * los hechos se registran y notifican con {@link SafetyEventService}. El mensaje FCM al menor solo
 * lleva el identificador de la solicitud (RNF-PRI-07) y se envía después de confirmar.
 */
public final class VerificationService {

  public static final String KIND_LOCATION_REQUEST = "LOCATION_REQUEST";

  private final DeviceRepository devices;
  private final DestinationRepository destinations;
  private final WatchSessionRepository sessions;
  private final DeviceEventStore deviceEvents;
  private final LocationRequestStore locationRequests;
  private final LocationSampleStore locationSamples;
  private final VerificationTaskScheduler tasks;
  private final PushSender pushSender;
  private final SafetyEventService safetyEvents;
  private final ChildLock childLock;
  private final UnitOfWork unitOfWork;
  private final Clock clock;
  private final VigilanceSettings settings;

  public VerificationService(
      DeviceRepository devices,
      DestinationRepository destinations,
      WatchSessionRepository sessions,
      DeviceEventStore deviceEvents,
      LocationRequestStore locationRequests,
      LocationSampleStore locationSamples,
      VerificationTaskScheduler tasks,
      PushSender pushSender,
      SafetyEventService safetyEvents,
      ChildLock childLock,
      UnitOfWork unitOfWork,
      Clock clock,
      VigilanceSettings settings) {
    this.devices = Objects.requireNonNull(devices, "devices");
    this.destinations = Objects.requireNonNull(destinations, "destinations");
    this.sessions = Objects.requireNonNull(sessions, "sessions");
    this.deviceEvents = Objects.requireNonNull(deviceEvents, "deviceEvents");
    this.locationRequests = Objects.requireNonNull(locationRequests, "locationRequests");
    this.locationSamples = Objects.requireNonNull(locationSamples, "locationSamples");
    this.tasks = Objects.requireNonNull(tasks, "tasks");
    this.pushSender = Objects.requireNonNull(pushSender, "pushSender");
    this.safetyEvents = Objects.requireNonNull(safetyEvents, "safetyEvents");
    this.childLock = Objects.requireNonNull(childLock, "childLock");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.settings = Objects.requireNonNull(settings, "settings");
  }

  // -------------------------------------------------------------------------------------------
  // Programación (window-opened)
  // -------------------------------------------------------------------------------------------

  /** Al abrir la ventana: primer ciclo a los 20 minutos, si cae dentro de ella (SDD §9.2). */
  public void scheduleFirstCycle(WatchSessionId watchSessionId) {
    unitOfWork.inTransaction(() -> {
      sessions
          .findById(watchSessionId)
          .filter(session -> session.status().isOpen())
          .ifPresent(this::scheduleNext);
      return null;
    });
  }

  // -------------------------------------------------------------------------------------------
  // Tarea verification-due
  // -------------------------------------------------------------------------------------------

  public VerificationOutcome handleVerificationDue(WatchSessionId watchSessionId, int cycle) {
    List<DomainEvent> events = new ArrayList<>();
    PendingPush[] push = new PendingPush[1];
    VerificationOutcome outcome =
        unitOfWork.inTransaction(() -> {
          Optional<WatchSession> found = lockedSession(watchSessionId);
          if (found.isEmpty() || !found.get().isCurrentVerificationCycle(cycle)) {
            return VerificationOutcome.OBSOLETE;
          }
          WatchSession session = found.get();
          Optional<Destination> destination = destinations.findById(session.destinationId());
          if (destination.isEmpty()) {
            return VerificationOutcome.OBSOLETE;
          }
          Instant now = clock.instant();
          Optional<LocationFix> reusable =
              deviceEvents
                  .latestLocation(session.childId())
                  .filter(fix -> SessionPositionEvaluator.isReusable(fix, now, settings));
          if (reusable.isPresent()) {
            evaluate(session, destination.get(), reusable.get(), now, UUID.randomUUID(), events);
            session.completeVerificationCycle(cycle, now);
            sessions.save(session);
            scheduleNext(session);
            return VerificationOutcome.REUSED_READING;
          }
          Optional<String> token =
              devices.findActiveByChild(session.childId()).flatMap(Device::pushToken);
          if (token.isEmpty()) {
            return fail(session, cycle, now, events);
          }
          UUID requestId =
              locationRequests.create(
                  session.childId(), LocationRequestStore.VERIFICATION, session.id());
          tasks.scheduleVerificationTimeout(
              session.id(), cycle, requestId, now.plus(settings.verificationResponseTimeout()));
          push[0] = new PendingPush(token.get(), requestId, session.childId().value().toString());
          return VerificationOutcome.LOCATION_REQUESTED;
        });
    safetyEvents.publishAfterCommit(events);
    if (push[0] != null) {
      send(push[0]);
    }
    return outcome;
  }

  // -------------------------------------------------------------------------------------------
  // Tarea verification-timeout
  // -------------------------------------------------------------------------------------------

  public VerificationOutcome handleVerificationTimeout(
      WatchSessionId watchSessionId, int cycle, UUID locationRequestId) {
    List<DomainEvent> events = new ArrayList<>();
    VerificationOutcome outcome =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          if (!locationRequests.markTimedOut(locationRequestId, now)) {
            return VerificationOutcome.ANSWERED;
          }
          Optional<WatchSession> found = lockedSession(watchSessionId);
          if (found.isEmpty() || !found.get().isCurrentVerificationCycle(cycle)) {
            return VerificationOutcome.OBSOLETE;
          }
          return fail(found.get(), cycle, now, events);
        });
    safetyEvents.publishAfterCommit(events);
    return outcome;
  }

  // -------------------------------------------------------------------------------------------
  // POST /device/locations
  // -------------------------------------------------------------------------------------------

  /**
   * Guarda la lectura (location_sample), marca la solicitud respondida y la evalúa en cada sesión
   * abierta del menor. Una respuesta tardía (solicitud vencida) se guarda, pero no cierra el ciclo:
   * queda para el historial y el ciclo siguiente (SDD §9.4).
   */
  public Result<Void> recordDeviceLocation(DeviceId deviceId, DeviceLocationCommand command) {
    Result<LocationFix> parsed = parse(command);
    if (parsed.isFailure()) {
      return Result.failure(parsed.error());
    }
    LocationFix fix = parsed.orElseThrow();
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Optional<Device> device = devices.findById(deviceId).filter(Device::isActive);
          if (device.isEmpty()) {
            return Result.failure(Errors.Device.NOT_PAIRED);
          }
          Instant now = clock.instant();
          device.get().markSeen(now);
          devices.save(device.get());
          Optional<LocationRequestStore.PendingRequest> request =
              Optional.ofNullable(command.locationRequestId())
                  .flatMap(locationRequests::findPending)
                  .filter(pending -> pending.childId().equals(device.get().childId()));
          request.ifPresent(
              pending -> locationRequests.markFulfilled(pending.locationRequestId(), now));
          locationSamples.save(
              deviceId,
              device.get().childId(),
              request.map(LocationRequestStore.PendingRequest::locationRequestId).orElse(null),
              request.isPresent() ? request.get().reason() : "event",
              fix);
          childLock.lock(device.get().childId());
          UUID sourceId =
              Objects.requireNonNullElseGet(command.locationRequestId(), UUID::randomUUID);
          for (WatchSession session : sessions.findOpenByChild(device.get().childId())) {
            Optional<Destination> destination = destinations.findById(session.destinationId());
            if (destination.isEmpty()) {
              continue;
            }
            evaluate(session, destination.get(), fix, now, sourceId, events);
            boolean answersCycle =
                request
                    .flatMap(pending -> Optional.ofNullable(pending.watchSessionId()))
                    .map(session.id()::equals)
                    .orElse(false);
            if (answersCycle) {
              int pendingCycle = session.verificationCycle() + 1;
              session.completeVerificationCycle(pendingCycle, now);
              scheduleNext(session);
            }
            sessions.save(session);
          }
          return Result.ok();
        });
    if (result.isSuccess()) {
      safetyEvents.publishAfterCommit(events);
    }
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Tarea departure-confirmation
  // -------------------------------------------------------------------------------------------

  /**
   * A los 3 minutos de sospechar la salida: con una lectura reutilizable posterior a la sospecha se
   * decide en el momento; si no, se pide una lectura nueva y la respuesta decide (RF-032, SDD
   * §9.3).
   */
  public VerificationOutcome handleDepartureConfirmation(WatchSessionId watchSessionId) {
    List<DomainEvent> events = new ArrayList<>();
    PendingPush[] push = new PendingPush[1];
    VerificationOutcome outcome =
        unitOfWork.inTransaction(() -> {
          Optional<WatchSession> found = lockedSession(watchSessionId);
          if (found.isEmpty() || found.get().pendingDepartureSince().isEmpty()) {
            return VerificationOutcome.OBSOLETE;
          }
          WatchSession session = found.get();
          Instant suspectedAt = session.pendingDepartureSince().orElseThrow();
          Optional<Destination> destination = destinations.findById(session.destinationId());
          if (destination.isEmpty()) {
            return VerificationOutcome.OBSOLETE;
          }
          Instant now = clock.instant();
          Optional<LocationFix> fresh =
              deviceEvents
                  .latestLocation(session.childId())
                  .filter(fix -> fix.capturedAt().isAfter(suspectedAt))
                  .filter(fix -> SessionPositionEvaluator.isReusable(fix, now, settings));
          if (fresh.isPresent()) {
            evaluate(session, destination.get(), fresh.get(), now, UUID.randomUUID(), events);
            sessions.save(session);
            return VerificationOutcome.REUSED_READING;
          }
          Optional<String> token =
              devices.findActiveByChild(session.childId()).flatMap(Device::pushToken);
          if (token.isEmpty()) {
            return VerificationOutcome.NO_DEVICE;
          }
          UUID requestId =
              locationRequests.create(session.childId(), LocationRequestStore.VERIFICATION, null);
          push[0] = new PendingPush(token.get(), requestId, session.childId().value().toString());
          return VerificationOutcome.LOCATION_REQUESTED;
        });
    safetyEvents.publishAfterCommit(events);
    if (push[0] != null) {
      send(push[0]);
    }
    return outcome;
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  private Optional<WatchSession> lockedSession(WatchSessionId watchSessionId) {
    Optional<mx.saferoute.domain.model.child.ChildId> childId =
        sessions.findChildId(watchSessionId);
    if (childId.isEmpty()) {
      return Optional.empty();
    }
    childLock.lock(childId.get());
    return sessions.findById(watchSessionId);
  }

  /** Aplica la decisión de la lectura al agregado (SDD §9.3). */
  private void evaluate(
      WatchSession session,
      Destination destination,
      LocationFix fix,
      Instant now,
      UUID sourceId,
      List<DomainEvent> events) {
    PositionDecision decision =
        SessionPositionEvaluator.evaluate(session, destination, fix, now, settings);
    Result<Void> applied =
        switch (decision) {
          case REGISTER_ARRIVAL ->
              session.recordArrival(arrivalTime(session, fix), DetectedBy.VERIFICATION, fix);
          case REGISTER_RETURN ->
              session.recordReturn(fix.capturedAt(), DetectedBy.VERIFICATION, fix);
          case CONFIRMED_INSIDE -> {
            session.clearSuspectedDeparture();
            yield Result.ok();
          }
          case SUSPECT_DEPARTURE -> {
            session.suspectDeparture(now);
            tasks.scheduleDepartureConfirmation(
                session.id(), now.plus(settings.departureConfirmationDelay()));
            yield Result.ok();
          }
          case CONFIRM_DEPARTURE ->
              session.recordDeparture(fix.capturedAt(), DetectedBy.VERIFICATION, fix);
          default -> Result.ok();
        };
    if (applied.isSuccess()) {
      safetyEvents.recordFromVerification(session, sourceId, events);
    }
  }

  private static Instant arrivalTime(WatchSession session, LocationFix fix) {
    return fix.capturedAt().isBefore(session.window().startsAt())
        ? session.window().startsAt()
        : fix.capturedAt();
  }

  /** Ciclo sin lectura: reintento a 10 minutos o alerta de sin conexión (SDD §9.3). */
  private VerificationOutcome fail(
      WatchSession session, int cycle, Instant now, List<DomainEvent> events) {
    Instant lastSeen =
        devices.findActiveByChild(session.childId()).flatMap(Device::lastSeenAt).orElse(null);
    VerificationFailureOutcome failure =
        session.failVerificationCycle(cycle, now, lastSeen, settings);
    safetyEvents.recordFromVerification(session, UUID.randomUUID(), events);
    sessions.save(session);
    Optional<Instant> planned = session.nextVerificationDueAt(settings);
    if (failure == VerificationFailureOutcome.RETRY_LATER) {
      Instant retry = now.plus(settings.failedCheckRetryDelay());
      Instant at = planned.filter(next -> next.isBefore(retry)).orElse(retry);
      if (at.isBefore(session.window().endsAt())) {
        tasks.scheduleVerificationDue(session.id(), session.verificationCycle() + 1, at);
      }
      return devices.findActiveByChild(session.childId()).flatMap(Device::pushToken).isEmpty()
          ? VerificationOutcome.NO_DEVICE
          : VerificationOutcome.RETRY_LATER;
    }
    planned.ifPresent(
        at -> tasks.scheduleVerificationDue(session.id(), session.verificationCycle() + 1, at));
    return VerificationOutcome.OFFLINE_ALERTED;
  }

  private void scheduleNext(WatchSession session) {
    session
        .nextVerificationDueAt(settings)
        .ifPresent(
            at -> tasks.scheduleVerificationDue(session.id(), session.verificationCycle() + 1, at));
  }

  private Result<LocationFix> parse(DeviceLocationCommand command) {
    if (command.latitude() == null
        || command.longitude() == null
        || command.accuracyMeters() == null
        || command.capturedAt() == null
        || command.accuracyMeters() < 0) {
      return Result.failure(Errors.Validation.INVALID_INPUT.withDescription("Lectura incompleta"));
    }
    Instant now = clock.instant();
    if (command.capturedAt().isAfter(now.plus(settings.clockSkewTolerance()))
        || command.capturedAt().isBefore(now.minus(SafetyEventService.MAX_EVENT_AGE))) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("Hora de la lectura fuera de rango"));
    }
    Result<GeoPoint> point = GeoPoint.of(command.latitude(), command.longitude());
    if (point.isFailure()) {
      return Result.failure(point.error());
    }
    Instant capturedAt = command.capturedAt().isAfter(now) ? now : command.capturedAt();
    return Result.success(
        new LocationFix(
            point.orElseThrow(), command.accuracyMeters(), capturedAt, command.isMock()));
  }

  /** Mensaje de datos de prioridad alta: solo el identificador de la solicitud (RNF-PRI-07). */
  private void send(PendingPush push) {
    pushSender.send(
        new PushMessage(
            push.token(),
            Map.of("kind", KIND_LOCATION_REQUEST, "locationRequestId", push.requestId().toString()),
            true,
            "location:" + push.childId()));
  }

  private record PendingPush(String token, UUID requestId, String childId) {}
}
