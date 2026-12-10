package mx.saferoute.domain.model.event;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.jspecify.annotations.Nullable;

/** Agregado SafetyEvent: inmutable una vez registrado. Retención de 30 días (RNF-PRI-03). */
public final class SafetyEvent extends AggregateRoot<SafetyEventId> {

  private final SafetyEventId id;
  private final SafetyEventType type;
  private final ChildId childId;
  private final @Nullable WatchSessionId watchSessionId;
  private final @Nullable DestinationId destinationId;
  private final Instant occurredAt;
  private final @Nullable LocationFix location;
  private final @Nullable DetectedBy detectedBy;
  private final @Nullable GuardianId actorGuardianId;
  private final DedupKey dedupKey;

  private SafetyEvent(
      SafetyEventId id,
      SafetyEventType type,
      ChildId childId,
      @Nullable WatchSessionId watchSessionId,
      @Nullable DestinationId destinationId,
      Instant occurredAt,
      @Nullable LocationFix location,
      @Nullable DetectedBy detectedBy,
      @Nullable GuardianId actorGuardianId,
      DedupKey dedupKey) {
    this.id = Objects.requireNonNull(id, "id");
    this.type = Objects.requireNonNull(type, "type");
    this.childId = Objects.requireNonNull(childId, "childId");
    this.watchSessionId = watchSessionId;
    this.destinationId = destinationId;
    this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    this.location = location;
    this.detectedBy = detectedBy;
    this.actorGuardianId = actorGuardianId;
    this.dedupKey = Objects.requireNonNull(dedupKey, "dedupKey");
  }

  /** Registra un evento de la vigilancia o del dispositivo. */
  public static SafetyEvent record(
      SafetyEventType type,
      ChildId childId,
      @Nullable WatchSessionId watchSessionId,
      @Nullable DestinationId destinationId,
      Instant occurredAt,
      @Nullable LocationFix location,
      @Nullable DetectedBy detectedBy,
      DedupKey dedupKey) {
    if (type == SafetyEventType.LOCATION_QUERY) {
      throw new IllegalArgumentException(
          "Una consulta de ubicación se registra con locationQuery()");
    }
    return create(
        type,
        childId,
        watchSessionId,
        destinationId,
        occurredAt,
        location,
        detectedBy,
        null,
        dedupKey);
  }

  /** Consulta de ubicación de un tutor, visible para los demás tutores (RF-051). */
  public static SafetyEvent locationQuery(
      ChildId childId, GuardianId actorGuardianId, Instant occurredAt, DedupKey dedupKey) {
    return create(
        SafetyEventType.LOCATION_QUERY,
        childId,
        null,
        null,
        occurredAt,
        null,
        DetectedBy.ON_DEMAND,
        Objects.requireNonNull(actorGuardianId, "actorGuardianId"),
        dedupKey);
  }

  private static SafetyEvent create(
      SafetyEventType type,
      ChildId childId,
      @Nullable WatchSessionId watchSessionId,
      @Nullable DestinationId destinationId,
      Instant occurredAt,
      @Nullable LocationFix location,
      @Nullable DetectedBy detectedBy,
      @Nullable GuardianId actorGuardianId,
      DedupKey dedupKey) {
    SafetyEvent event =
        new SafetyEvent(
            SafetyEventId.newId(),
            type,
            childId,
            watchSessionId,
            destinationId,
            occurredAt,
            location,
            detectedBy,
            actorGuardianId,
            dedupKey);
    event.raise(new SafetyEventRecorded(event.id, type, childId, destinationId, occurredAt));
    return event;
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static SafetyEvent rehydrate(
      SafetyEventId id,
      SafetyEventType type,
      ChildId childId,
      @Nullable WatchSessionId watchSessionId,
      @Nullable DestinationId destinationId,
      Instant occurredAt,
      @Nullable LocationFix location,
      @Nullable DetectedBy detectedBy,
      @Nullable GuardianId actorGuardianId,
      DedupKey dedupKey) {
    return new SafetyEvent(
        id,
        type,
        childId,
        watchSessionId,
        destinationId,
        occurredAt,
        location,
        detectedBy,
        actorGuardianId,
        dedupKey);
  }

  /** Ubicación simulada detectada: la notificación lo indica (RT-04). */
  public boolean isLocationUnverified() {
    return location != null && location.isMock();
  }

  @Override
  public SafetyEventId id() {
    return id;
  }

  public SafetyEventType type() {
    return type;
  }

  public ChildId childId() {
    return childId;
  }

  public Optional<WatchSessionId> watchSessionId() {
    return Optional.ofNullable(watchSessionId);
  }

  public Optional<DestinationId> destinationId() {
    return Optional.ofNullable(destinationId);
  }

  public Instant occurredAt() {
    return occurredAt;
  }

  public Optional<LocationFix> location() {
    return Optional.ofNullable(location);
  }

  public Optional<DetectedBy> detectedBy() {
    return Optional.ofNullable(detectedBy);
  }

  public Optional<GuardianId> actorGuardianId() {
    return Optional.ofNullable(actorGuardianId);
  }

  public DedupKey dedupKey() {
    return dedupKey;
  }
}
