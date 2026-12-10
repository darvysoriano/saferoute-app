package mx.saferoute.domain.model.location;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.jspecify.annotations.Nullable;

/** Agregado LocationRequest. Una respuesta tardía no cambia el resultado: queda solo como dato. */
public final class LocationRequest extends AggregateRoot<LocationRequestId> {

  private final LocationRequestId id;
  private final ChildId childId;
  private final LocationRequestReason reason;
  private final @Nullable GuardianId requestedBy;
  private final @Nullable WatchSessionId watchSessionId;
  private final Instant requestedAt;
  private final Instant deadline;
  private LocationRequestStatus status;
  private @Nullable Instant respondedAt;

  private LocationRequest(
      LocationRequestId id,
      ChildId childId,
      LocationRequestReason reason,
      @Nullable GuardianId requestedBy,
      @Nullable WatchSessionId watchSessionId,
      Instant requestedAt,
      Instant deadline,
      LocationRequestStatus status,
      @Nullable Instant respondedAt) {
    this.id = Objects.requireNonNull(id, "id");
    this.childId = Objects.requireNonNull(childId, "childId");
    this.reason = Objects.requireNonNull(reason, "reason");
    this.requestedBy = requestedBy;
    this.watchSessionId = watchSessionId;
    this.requestedAt = Objects.requireNonNull(requestedAt, "requestedAt");
    this.deadline = Objects.requireNonNull(deadline, "deadline");
    this.status = Objects.requireNonNull(status, "status");
    this.respondedAt = respondedAt;
  }

  /** Consulta del tutor (RF-050). */
  public static LocationRequest onDemand(
      ChildId childId, GuardianId requestedBy, Instant now, VigilanceSettings settings) {
    return create(childId, LocationRequestReason.ON_DEMAND, requestedBy, null, now, settings);
  }

  /** Solicitud del sistema ligada a una sesión (verificación, plazo de llegada o confirmación). */
  public static LocationRequest forSession(
      ChildId childId,
      LocationRequestReason reason,
      WatchSessionId watchSessionId,
      Instant now,
      VigilanceSettings settings) {
    if (reason == LocationRequestReason.ON_DEMAND) {
      throw new IllegalArgumentException("Una consulta del tutor no está ligada a una sesión");
    }
    return create(childId, reason, null, watchSessionId, now, settings);
  }

  private static LocationRequest create(
      ChildId childId,
      LocationRequestReason reason,
      @Nullable GuardianId requestedBy,
      @Nullable WatchSessionId watchSessionId,
      Instant now,
      VigilanceSettings settings) {
    Instant deadline = now.plus(timeoutFor(reason, settings));
    LocationRequest request =
        new LocationRequest(
            LocationRequestId.newId(),
            childId,
            reason,
            requestedBy,
            watchSessionId,
            now,
            deadline,
            LocationRequestStatus.PENDING,
            null);
    request.raise(new LocationRequested(request.id, childId, reason, deadline, now));
    return request;
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static LocationRequest rehydrate(
      LocationRequestId id,
      ChildId childId,
      LocationRequestReason reason,
      @Nullable GuardianId requestedBy,
      @Nullable WatchSessionId watchSessionId,
      Instant requestedAt,
      Instant deadline,
      LocationRequestStatus status,
      @Nullable Instant respondedAt) {
    return new LocationRequest(
        id,
        childId,
        reason,
        requestedBy,
        watchSessionId,
        requestedAt,
        deadline,
        status,
        respondedAt);
  }

  public static Duration timeoutFor(LocationRequestReason reason, VigilanceSettings settings) {
    return switch (reason) {
      case ON_DEMAND -> settings.onDemandTimeout();
      case VERIFICATION -> settings.verificationResponseTimeout();
      case ARRIVAL_DEADLINE, ARRIVAL_CONFIRMATION -> settings.arrivalConfirmationTimeout();
    };
  }

  /**
   * Registra la respuesta del dispositivo. Devuelve {@code true} si llegó a tiempo y cumplió la
   * solicitud; una respuesta tardía o repetida devuelve {@code false} y no cambia el estado.
   */
  public boolean fulfill(LocationFix location, Instant receivedAt) {
    if (status != LocationRequestStatus.PENDING || receivedAt.isAfter(deadline)) {
      return false;
    }
    status = LocationRequestStatus.FULFILLED;
    respondedAt = receivedAt;
    raise(new LocationRequestFulfilled(id, childId, reason, location, receivedAt));
    return true;
  }

  /** Vence el plazo; sin efecto si ya se cumplió o si aún no llega la hora límite. */
  public boolean timeOut(Instant now) {
    if (status != LocationRequestStatus.PENDING || now.isBefore(deadline)) {
      return false;
    }
    status = LocationRequestStatus.TIMED_OUT;
    raise(new LocationRequestTimedOut(id, childId, reason, now));
    return true;
  }

  @Override
  public LocationRequestId id() {
    return id;
  }

  public ChildId childId() {
    return childId;
  }

  public LocationRequestReason reason() {
    return reason;
  }

  public Optional<GuardianId> requestedBy() {
    return Optional.ofNullable(requestedBy);
  }

  public Optional<WatchSessionId> watchSessionId() {
    return Optional.ofNullable(watchSessionId);
  }

  public Instant requestedAt() {
    return requestedAt;
  }

  public Instant deadline() {
    return deadline;
  }

  public LocationRequestStatus status() {
    return status;
  }

  public Optional<Instant> respondedAt() {
    return Optional.ofNullable(respondedAt);
  }
}
