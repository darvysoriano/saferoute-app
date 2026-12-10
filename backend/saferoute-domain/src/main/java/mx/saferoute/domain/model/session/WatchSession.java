package mx.saferoute.domain.model.session;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.destination.DestinationScheduleId;
import org.jspecify.annotations.Nullable;

/**
 * Agregado WatchSession (SDD §4.5). Las transiciones permitidas las define {@link
 * WatchSessionStateMachine}; este agregado aplica además las invariantes de la sesión: una sola
 * llegada notificada, salidas solo dentro de la ventana y una sola alerta de sin conexión.
 *
 * <p>Las operaciones repetidas o que llegan tarde (temporizadores obsoletos, reintentos) no fallan:
 * se ignoran sin efecto, porque el procesamiento es "al menos una vez" (RNF-FIA-04).
 */
public final class WatchSession extends AggregateRoot<WatchSessionId> {

  private final WatchSessionId id;
  private final DestinationScheduleId destinationScheduleId;
  private final DestinationId destinationId;
  private final ChildId childId;
  private final SessionWindow window;
  private WatchSessionStatus status;
  private @Nullable Instant arrivedAt;
  private @Nullable Instant lastDepartedAt;
  private int verificationCycle;
  private @Nullable Instant lastVerifiedAt;
  private @Nullable Instant pendingDepartureSince;
  private int consecutiveFailedChecks;
  private boolean isOfflineAlerted;

  private WatchSession(
      WatchSessionId id,
      DestinationScheduleId destinationScheduleId,
      DestinationId destinationId,
      ChildId childId,
      SessionWindow window,
      WatchSessionStatus status,
      @Nullable Instant arrivedAt,
      @Nullable Instant lastDepartedAt,
      int verificationCycle,
      @Nullable Instant lastVerifiedAt,
      @Nullable Instant pendingDepartureSince,
      int consecutiveFailedChecks,
      boolean isOfflineAlerted) {
    this.id = Objects.requireNonNull(id, "id");
    this.destinationScheduleId =
        Objects.requireNonNull(destinationScheduleId, "destinationScheduleId");
    this.destinationId = Objects.requireNonNull(destinationId, "destinationId");
    this.childId = Objects.requireNonNull(childId, "childId");
    this.window = Objects.requireNonNull(window, "window");
    this.status = Objects.requireNonNull(status, "status");
    this.arrivedAt = arrivedAt;
    this.lastDepartedAt = lastDepartedAt;
    this.verificationCycle = verificationCycle;
    this.lastVerifiedAt = lastVerifiedAt;
    this.pendingDepartureSince = pendingDepartureSince;
    this.consecutiveFailedChecks = consecutiveFailedChecks;
    this.isOfflineAlerted = isOfflineAlerted;
  }

  /** Materializa una sesión para una ocurrencia del horario (SDD §4.6). */
  public static WatchSession schedule(
      DestinationScheduleId destinationScheduleId,
      DestinationId destinationId,
      ChildId childId,
      SessionWindow window) {
    return new WatchSession(
        WatchSessionId.newId(),
        destinationScheduleId,
        destinationId,
        childId,
        window,
        WatchSessionStatus.SCHEDULED,
        null,
        null,
        0,
        null,
        null,
        0,
        false);
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static WatchSession rehydrate(
      WatchSessionId id,
      DestinationScheduleId destinationScheduleId,
      DestinationId destinationId,
      ChildId childId,
      SessionWindow window,
      WatchSessionStatus status,
      @Nullable Instant arrivedAt,
      @Nullable Instant lastDepartedAt,
      int verificationCycle,
      @Nullable Instant lastVerifiedAt,
      @Nullable Instant pendingDepartureSince,
      int consecutiveFailedChecks,
      boolean isOfflineAlerted) {
    return new WatchSession(
        id,
        destinationScheduleId,
        destinationId,
        childId,
        window,
        status,
        arrivedAt,
        lastDepartedAt,
        verificationCycle,
        lastVerifiedAt,
        pendingDepartureSince,
        consecutiveFailedChecks,
        isOfflineAlerted);
  }

  /** Abre la ventana: {@code scheduled → awaiting}. Una apertura repetida no tiene efecto. */
  public Result<Void> open(Instant now) {
    if (status != WatchSessionStatus.SCHEDULED) {
      return Result.ok();
    }
    Result<Void> transition = transitionTo(WatchSessionStatus.AWAITING);
    if (transition.isSuccess()) {
      raise(new WatchSessionOpened(id, childId, destinationId, now));
    }
    return transition;
  }

  /**
   * Registra una llegada validada (RF-030, RF-031). Con la sesión en {@code away} es un reingreso;
   * con {@code present}, una llegada repetida sin efecto. Fuera de la ventana falla con SES-002: el
   * evento queda solo en el historial.
   */
  public Result<Void> recordArrival(
      Instant arrivalAt, DetectedBy detectedBy, @Nullable LocationFix location) {
    if (!window.contains(arrivalAt)) {
      return Result.failure(Errors.Session.TRANSITION_NOT_ALLOWED);
    }
    return switch (status) {
      case PRESENT -> Result.ok();
      case AWAY -> recordReturn(arrivalAt, detectedBy, location);
      case AWAITING, OVERDUE -> {
        boolean isLate = status == WatchSessionStatus.OVERDUE;
        Result<Void> transition = transitionTo(WatchSessionStatus.PRESENT);
        if (transition.isSuccess()) {
          arrivedAt = arrivalAt;
          pendingDepartureSince = null;
          raise(
              new ArrivalRecorded(
                  id, childId, destinationId, isLate, detectedBy, location, arrivalAt));
        }
        yield transition;
      }
      default -> Result.failure(Errors.Session.TRANSITION_NOT_ALLOWED);
    };
  }

  /** Alerta de no llegada (RF-034): solo desde {@code awaiting}; en otro estado no tiene efecto. */
  public Result<Void> markArrivalOverdue(Instant now, @Nullable LocationFix lastKnownLocation) {
    if (status != WatchSessionStatus.AWAITING) {
      return Result.ok();
    }
    Result<Void> transition = transitionTo(WatchSessionStatus.OVERDUE);
    if (transition.isSuccess()) {
      raise(new ArrivalOverdue(id, childId, destinationId, lastKnownLocation, now));
    }
    return transition;
  }

  /** Primera lectura fuera del destino: la salida se confirma más tarde (SDD §9.3). */
  public void suspectDeparture(Instant now) {
    if (status == WatchSessionStatus.PRESENT && pendingDepartureSince == null) {
      pendingDepartureSince = now;
    }
  }

  /** Una lectura posterior confirmó que el menor sigue en el destino. */
  public void clearSuspectedDeparture() {
    pendingDepartureSince = null;
  }

  /** La salida sospechada ya cumplió el tiempo de confirmación (3 minutos, RF-032). */
  public boolean isDepartureConfirmable(Instant now, VigilanceSettings settings) {
    return pendingDepartureSince != null
        && !now.isBefore(pendingDepartureSince.plus(settings.departureConfirmationDelay()));
  }

  /** Salida confirmada (RF-032): {@code present → away}, solo dentro de la ventana. */
  public Result<Void> recordDeparture(
      Instant departedAt, DetectedBy detectedBy, @Nullable LocationFix location) {
    if (status == WatchSessionStatus.AWAY) {
      return Result.ok();
    }
    if (status != WatchSessionStatus.PRESENT || !window.contains(departedAt)) {
      return Result.failure(Errors.Session.TRANSITION_NOT_ALLOWED);
    }
    Result<Void> transition = transitionTo(WatchSessionStatus.AWAY);
    if (transition.isSuccess()) {
      lastDepartedAt = departedAt;
      pendingDepartureSince = null;
      raise(new DepartureRecorded(id, childId, destinationId, detectedBy, location, departedAt));
    }
    return transition;
  }

  /** Reingreso (RF-033): {@code away → present}. */
  public Result<Void> recordReturn(
      Instant returnedAt, DetectedBy detectedBy, @Nullable LocationFix location) {
    if (status == WatchSessionStatus.PRESENT) {
      return Result.ok();
    }
    if (!window.contains(returnedAt)) {
      return Result.failure(Errors.Session.TRANSITION_NOT_ALLOWED);
    }
    Result<Void> transition = transitionTo(WatchSessionStatus.PRESENT);
    if (transition.isSuccess()) {
      raise(new ReturnRecorded(id, childId, destinationId, detectedBy, location, returnedAt));
    }
    return transition;
  }

  /**
   * Hora planificada del ciclo de verificación {@code cycle} (empieza en 1): sin acumular retrasos.
   */
  public Instant verificationDueAt(int cycle, VigilanceSettings settings) {
    if (cycle < 1) {
      throw new IllegalArgumentException("El ciclo empieza en 1");
    }
    return window.startsAt().plus(settings.verificationInterval().multipliedBy(cycle));
  }

  /** Siguiente ciclo, si su hora planificada cae dentro de la ventana (SDD §9.2). */
  public Optional<Instant> nextVerificationDueAt(VigilanceSettings settings) {
    Instant next = verificationDueAt(verificationCycle + 1, settings);
    return status.isOpen() && !next.isAfter(window.endsAt()) ? Optional.of(next) : Optional.empty();
  }

  /** La tarea del ciclo {@code cycle} sigue vigente; si no, se descarta por obsoleta. */
  public boolean isCurrentVerificationCycle(int cycle) {
    return status.isOpen() && cycle == verificationCycle + 1;
  }

  /** Ciclo con lectura válida: avanza el ciclo y reinicia los fallos consecutivos. */
  public void completeVerificationCycle(int cycle, Instant now) {
    if (isCurrentVerificationCycle(cycle)) {
      verificationCycle = cycle;
      lastVerifiedAt = now;
      consecutiveFailedChecks = 0;
    }
  }

  /**
   * Ciclo sin respuesta del dispositivo. Si el último contacto supera el umbral de sin conexión,
   * emite la alerta una sola vez por sesión (RF-041); si no, se reintenta más tarde.
   */
  public VerificationFailureOutcome failVerificationCycle(
      int cycle, Instant now, @Nullable Instant deviceLastSeenAt, VigilanceSettings settings) {
    if (isCurrentVerificationCycle(cycle)) {
      verificationCycle = cycle;
    }
    consecutiveFailedChecks++;
    boolean isSilent =
        deviceLastSeenAt == null
            || Duration.between(deviceLastSeenAt, now).compareTo(settings.offlineThreshold()) > 0;
    if (!isSilent) {
      return VerificationFailureOutcome.RETRY_LATER;
    }
    if (isOfflineAlerted) {
      return VerificationFailureOutcome.ALREADY_ALERTED;
    }
    isOfflineAlerted = true;
    raise(new DeviceOfflineDetected(id, childId, deviceLastSeenAt, now));
    return VerificationFailureOutcome.OFFLINE_ALERTED;
  }

  /**
   * Silencio del dispositivo detectado sin esperar al ciclo de verificación (RF-041): sin contacto
   * durante más del umbral, contado desde el último contacto o desde la apertura de la ventana si
   * fue anterior, emite la alerta una sola vez por sesión. Devuelve si la emitió.
   */
  public boolean detectDeviceSilence(
      Instant now, @Nullable Instant deviceLastSeenAt, VigilanceSettings settings) {
    if (!status.isOpen() || isOfflineAlerted) {
      return false;
    }
    Instant reference =
        deviceLastSeenAt == null || deviceLastSeenAt.isBefore(window.startsAt())
            ? window.startsAt()
            : deviceLastSeenAt;
    if (Duration.between(reference, now).compareTo(settings.offlineThreshold()) <= 0) {
      return false;
    }
    isOfflineAlerted = true;
    raise(new DeviceOfflineDetected(id, childId, deviceLastSeenAt, now));
    return true;
  }

  /** El dispositivo volvió a reportar tras la alerta de sin conexión. */
  public void recordDeviceReconnected(Instant now) {
    consecutiveFailedChecks = 0;
    if (isOfflineAlerted) {
      isOfflineAlerted = false;
      raise(new DeviceReconnected(id, childId, now));
    }
  }

  /** Cierre de la ventana; sin efecto si la sesión ya terminó. */
  public Result<Void> close(Instant now) {
    if (status.isFinished()) {
      return Result.ok();
    }
    WatchSessionStatus finalStatus = status;
    Result<Void> transition = transitionTo(WatchSessionStatus.CLOSED);
    if (transition.isSuccess()) {
      pendingDepartureSince = null;
      raise(new WatchSessionClosed(id, childId, finalStatus, now));
    }
    return transition;
  }

  /**
   * Cancelación por pausa, edición o eliminación del destino (RF-025); sin efecto si ya terminó.
   */
  public Result<Void> cancel(Instant now) {
    if (status.isFinished()) {
      return Result.ok();
    }
    Result<Void> transition = transitionTo(WatchSessionStatus.CANCELLED);
    if (transition.isSuccess()) {
      pendingDepartureSince = null;
      raise(new WatchSessionCancelled(id, childId, now));
    }
    return transition;
  }

  private Result<Void> transitionTo(WatchSessionStatus target) {
    Result<WatchSessionStatus> transition = WatchSessionStateMachine.transition(status, target);
    if (transition.isFailure()) {
      return Result.failure(transition.error());
    }
    status = target;
    return Result.ok();
  }

  @Override
  public WatchSessionId id() {
    return id;
  }

  public DestinationScheduleId destinationScheduleId() {
    return destinationScheduleId;
  }

  public DestinationId destinationId() {
    return destinationId;
  }

  public ChildId childId() {
    return childId;
  }

  public SessionWindow window() {
    return window;
  }

  public WatchSessionStatus status() {
    return status;
  }

  public Optional<Instant> arrivedAt() {
    return Optional.ofNullable(arrivedAt);
  }

  public Optional<Instant> lastDepartedAt() {
    return Optional.ofNullable(lastDepartedAt);
  }

  public int verificationCycle() {
    return verificationCycle;
  }

  public Optional<Instant> lastVerifiedAt() {
    return Optional.ofNullable(lastVerifiedAt);
  }

  public Optional<Instant> pendingDepartureSince() {
    return Optional.ofNullable(pendingDepartureSince);
  }

  public int consecutiveFailedChecks() {
    return consecutiveFailedChecks;
  }

  public boolean isOfflineAlerted() {
    return isOfflineAlerted;
  }
}
