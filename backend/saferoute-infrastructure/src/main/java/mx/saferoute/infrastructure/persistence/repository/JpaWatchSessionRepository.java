package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.destination.DestinationScheduleId;
import mx.saferoute.domain.model.session.SessionWindow;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import mx.saferoute.infrastructure.persistence.entity.WatchSessionEntity;
import org.jspecify.annotations.Nullable;

/** Agregado WatchSession sobre la tabla watch_session. */
public final class JpaWatchSessionRepository implements WatchSessionRepository {

  private static final List<String> OPEN = List.of("awaiting", "overdue", "present", "away");

  private static final List<String> UNFINISHED =
      List.of("scheduled", "awaiting", "overdue", "present", "away");

  private final EntityManager entityManager;

  public JpaWatchSessionRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<WatchSession> findById(WatchSessionId watchSessionId) {
    return Optional.ofNullable(entityManager.find(WatchSessionEntity.class, watchSessionId.value()))
        .map(JpaWatchSessionRepository::toDomain);
  }

  @Override
  public Optional<ChildId> findChildId(WatchSessionId watchSessionId) {
    return entityManager
        .createQuery(
            "SELECT s.childId FROM WatchSessionEntity s WHERE s.watchSessionId = :id", UUID.class)
        .setParameter("id", watchSessionId.value())
        .getResultList()
        .stream()
        .findFirst()
        .map(ChildId::new);
  }

  @Override
  public Optional<WatchSession> findContaining(
      ChildId childId, DestinationId destinationId, Instant at) {
    return entityManager
        .createQuery(
            "SELECT s FROM WatchSessionEntity s WHERE s.childId = :childId"
                + " AND s.destinationId = :destinationId"
                + " AND s.windowStartsAt <= :at AND s.windowEndsAt >= :at"
                + " ORDER BY CASE WHEN s.status IN ('awaiting', 'overdue', 'present', 'away')"
                + " THEN 0 ELSE 1 END, s.windowStartsAt DESC",
            WatchSessionEntity.class)
        .setParameter("childId", childId.value())
        .setParameter("destinationId", destinationId.value())
        .setParameter("at", at)
        .setMaxResults(1)
        .getResultList()
        .stream()
        .findFirst()
        .map(JpaWatchSessionRepository::toDomain);
  }

  @Override
  public List<WatchSession> findOpenByChild(ChildId childId) {
    return entityManager
        .createQuery(
            "SELECT s FROM WatchSessionEntity s WHERE s.childId = :childId"
                + " AND s.status IN :statuses ORDER BY s.windowStartsAt",
            WatchSessionEntity.class)
        .setParameter("childId", childId.value())
        .setParameter("statuses", OPEN)
        .getResultList()
        .stream()
        .map(JpaWatchSessionRepository::toDomain)
        .toList();
  }

  @Override
  public Optional<WatchSession> findNextScheduledByChild(ChildId childId, Instant after) {
    return entityManager
        .createQuery(
            "SELECT s FROM WatchSessionEntity s WHERE s.childId = :childId"
                + " AND s.status = 'scheduled' AND s.windowStartsAt > :after"
                + " ORDER BY s.windowStartsAt",
            WatchSessionEntity.class)
        .setParameter("childId", childId.value())
        .setParameter("after", after)
        .setMaxResults(1)
        .getResultList()
        .stream()
        .findFirst()
        .map(JpaWatchSessionRepository::toDomain);
  }

  @Override
  public List<WatchSession> findOpen() {
    return entityManager
        .createQuery(
            "SELECT s FROM WatchSessionEntity s WHERE s.status IN :statuses"
                + " ORDER BY s.windowStartsAt",
            WatchSessionEntity.class)
        .setParameter("statuses", OPEN)
        .getResultList()
        .stream()
        .map(JpaWatchSessionRepository::toDomain)
        .toList();
  }

  @Override
  public List<WatchSession> findUnfinishedByDestination(DestinationId destinationId) {
    return entityManager
        .createQuery(
            "SELECT s FROM WatchSessionEntity s WHERE s.destinationId = :destinationId"
                + " AND s.status IN :statuses ORDER BY s.windowStartsAt",
            WatchSessionEntity.class)
        .setParameter("destinationId", destinationId.value())
        .setParameter("statuses", UNFINISHED)
        .getResultList()
        .stream()
        .map(JpaWatchSessionRepository::toDomain)
        .toList();
  }

  @Override
  public boolean insertIfAbsent(WatchSession session) {
    SessionWindow window = session.window();
    Instant deadline = window.arrivalDeadlineAt();
    return entityManager
            .createNativeQuery(
                "INSERT INTO watch_session (watch_session_id, destination_schedule_id,"
                    + " destination_id, child_id, session_date, window_starts_at, window_ends_at,"
                    + " arrival_deadline_at, status) VALUES (:id, :scheduleId, :destinationId,"
                    + " :childId, :sessionDate, :startsAt, :endsAt, CAST(:deadline AS timestamptz), :status)"
                    + " ON CONFLICT ON CONSTRAINT uq_watch_session_schedule_child_date DO NOTHING")
            .setParameter("id", session.id().value())
            .setParameter("scheduleId", session.destinationScheduleId().value())
            .setParameter("destinationId", session.destinationId().value())
            .setParameter("childId", session.childId().value())
            .setParameter("sessionDate", window.sessionDate())
            .setParameter("startsAt", window.startsAt())
            .setParameter("endsAt", window.endsAt())
            .setParameter("deadline", deadline)
            .setParameter("status", dbValue(session.status()))
            .executeUpdate()
        == 1;
  }

  @Override
  public void save(WatchSession session) {
    WatchSessionEntity entity = entityManager.find(WatchSessionEntity.class, session.id().value());
    if (entity == null) {
      throw new IllegalStateException("La sesión no existe; se inserta con insertIfAbsent");
    }
    entity.setStatus(dbValue(session.status()));
    entity.setArrivedAt(session.arrivedAt().orElse(null));
    entity.setLastDepartedAt(session.lastDepartedAt().orElse(null));
    entity.setVerificationCycle(session.verificationCycle());
    entity.setLastVerifiedAt(session.lastVerifiedAt().orElse(null));
    entity.setPendingDepartureSince(session.pendingDepartureSince().orElse(null));
    entity.setConsecutiveFailedChecks((short) session.consecutiveFailedChecks());
    entity.setIsOfflineAlerted(session.isOfflineAlerted());
  }

  @Override
  public void delete(WatchSession session) {
    WatchSessionEntity entity = entityManager.find(WatchSessionEntity.class, session.id().value());
    if (entity != null) {
      entityManager.remove(entity);
    }
  }

  private static String dbValue(WatchSessionStatus status) {
    return status.name().toLowerCase(Locale.ROOT);
  }

  private static WatchSession toDomain(WatchSessionEntity entity) {
    @Nullable Instant deadline = entity.getArrivalDeadlineAt();
    return WatchSession.rehydrate(
        new WatchSessionId(entity.getWatchSessionId()),
        new DestinationScheduleId(entity.getDestinationScheduleId()),
        new DestinationId(entity.getDestinationId()),
        new ChildId(entity.getChildId()),
        new SessionWindow(
            entity.getSessionDate(),
            entity.getWindowStartsAt(),
            entity.getWindowEndsAt(),
            deadline),
        WatchSessionStatus.valueOf(entity.getStatus().toUpperCase(Locale.ROOT)),
        entity.getArrivedAt(),
        entity.getLastDepartedAt(),
        entity.getVerificationCycle(),
        entity.getLastVerifiedAt(),
        entity.getPendingDepartureSince(),
        entity.getConsecutiveFailedChecks(),
        entity.isOfflineAlerted());
  }
}
