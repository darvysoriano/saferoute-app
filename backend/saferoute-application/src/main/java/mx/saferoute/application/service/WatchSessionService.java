package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.SessionTaskScheduler;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationSchedule;
import mx.saferoute.domain.model.session.SessionWindow;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import mx.saferoute.domain.rule.ScheduleWindow;

/**
 * Ciclo de vida de las sesiones de vigilancia (SDD §4.5, §4.6): materialización de las ventanas de
 * cada horario, apertura, cierre y cancelación. Las transiciones las valida el agregado con {@code
 * WatchSessionStateMachine}; aquí se decide cuándo aplicarlas.
 *
 * <p>Toda operación que modifica sesiones de un menor toma antes el bloqueo de ese menor. Las
 * tareas del Worker (window-opened, arrival-deadline, window-closed) se programan en la misma
 * transacción que crea la sesión.
 */
public final class WatchSessionService {

  /** Horizonte de materialización: las próximas 36 horas (SDD §4.6). */
  static final Duration HORIZON = Duration.ofHours(36);

  /** Se busca un día hacia atrás para incluir ventanas que ya empezaron y siguen abiertas. */
  private static final Duration LOOK_BACK = Duration.ofDays(1);

  private final DestinationRepository destinations;
  private final WatchSessionRepository sessions;
  private final SessionTaskScheduler tasks;
  private final ChildLock childLock;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public WatchSessionService(
      DestinationRepository destinations,
      WatchSessionRepository sessions,
      SessionTaskScheduler tasks,
      ChildLock childLock,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.destinations = Objects.requireNonNull(destinations, "destinations");
    this.sessions = Objects.requireNonNull(sessions, "sessions");
    this.tasks = Objects.requireNonNull(tasks, "tasks");
    this.childLock = Objects.requireNonNull(childLock, "childLock");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  // -------------------------------------------------------------------------------------------
  // Materialización (tarea session-materializer y cambios de destino)
  // -------------------------------------------------------------------------------------------

  /** Garantiza las sesiones de las próximas 36 horas de todos los destinos vigilables. */
  public int materializeUpcoming() {
    return unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      int created = 0;
      for (Destination destination : destinations.findAllWatchable()) {
        created += materialize(destination, now);
      }
      return created;
    });
  }

  /**
   * Materializa en línea las sesiones de un destino recién creado, reanudado o editado. Se ejecuta
   * dentro de la transacción del cambio.
   */
  public int materializeFor(Destination destination) {
    return unitOfWork.inTransaction(() -> materialize(destination, clock.instant()));
  }

  /**
   * Destino pausado o eliminado (RF-025, QA-CYC-04): las sesiones abiertas pasan a {@code
   * cancelled} y no se emiten más avisos; las que no se abrieron se borran, para que reanudar el
   * destino pueda volver a materializarlas.
   */
  public void cancelForDestination(Destination destination) {
    List<DomainEvent> events = new ArrayList<>();
    unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      for (WatchSession session : byChild(sessions.findUnfinishedByDestination(destination.id()))) {
        discard(session, now, events);
      }
      return null;
    });
    publish(events);
  }

  /**
   * Destino editado (RF-025, QA-CYC-05): la sesión en curso se conserva y sigue con el radio nuevo;
   * las programadas se borran y se vuelven a materializar con los horarios nuevos. Las sesiones de
   * un menor que el destino perdió se descartan.
   */
  public void replanForDestination(Destination destination) {
    List<DomainEvent> events = new ArrayList<>();
    unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      for (WatchSession session : byChild(sessions.findUnfinishedByDestination(destination.id()))) {
        boolean isPending = session.status() == WatchSessionStatus.SCHEDULED;
        boolean isUnassigned = !destination.isAssignedTo(session.childId());
        if (isPending || isUnassigned) {
          discard(session, now, events);
        }
      }
      materialize(destination, now);
      return null;
    });
    publish(events);
  }

  // -------------------------------------------------------------------------------------------
  // Tareas window-opened y window-closed
  // -------------------------------------------------------------------------------------------

  /** {@code scheduled → awaiting}. Una tarea obsoleta (sesión cancelada) no tiene efecto. */
  public Result<Void> openSession(WatchSessionId watchSessionId) {
    return applyToSession(watchSessionId, (session, now) -> session.open(now));
  }

  /** Cierre de la ventana; sin efecto si la sesión ya terminó. */
  public Result<Void> closeSession(WatchSessionId watchSessionId) {
    return applyToSession(watchSessionId, (session, now) -> session.close(now));
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  /** Borra la sesión si nunca se abrió; si está abierta, la cancela con la máquina de estados. */
  private void discard(WatchSession session, Instant now, List<DomainEvent> events) {
    childLock.lock(session.childId());
    if (session.status() == WatchSessionStatus.SCHEDULED) {
      sessions.delete(session);
      return;
    }
    session.cancel(now);
    sessions.save(session);
    events.addAll(session.pullDomainEvents());
  }

  private Result<Void> applyToSession(WatchSessionId watchSessionId, SessionChange change) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Optional<ChildId> childId = sessions.findChildId(watchSessionId);
          if (childId.isEmpty()) {
            return Result.ok();
          }
          childLock.lock(childId.get());
          WatchSession session = sessions.findById(watchSessionId).orElseThrow();
          Result<Void> applied = change.apply(session, clock.instant());
          if (applied.isFailure()) {
            return applied;
          }
          sessions.save(session);
          events.addAll(session.pullDomainEvents());
          return Result.ok();
        });
    if (result.isSuccess()) {
      publish(events);
    }
    return result;
  }

  /**
   * Crea las sesiones de las ventanas que terminan después de {@code now} y empiezan antes del
   * horizonte. Omite una ventana que se traslapa con una sesión sin terminar del mismo menor y
   * destino (la sesión en curso tras editar el destino). Una ventana ya abierta se abre de
   * inmediato; un plazo de llegada ya vencido no se programa.
   */
  private int materialize(Destination destination, Instant now) {
    if (!destination.isWatchable()) {
      return 0;
    }
    List<WatchSession> unfinished = sessions.findUnfinishedByDestination(destination.id());
    int created = 0;
    for (DestinationSchedule schedule : destination.activeSchedules()) {
      List<SessionWindow> windows =
          ScheduleWindow.occurrencesStartingBetween(
                  schedule, destination.timeZone(), now.minus(LOOK_BACK), now.plus(HORIZON))
              .stream()
              .filter(window -> window.endsAt().isAfter(now))
              .toList();
      for (ChildId childId : destination.childIds()) {
        for (SessionWindow window : windows) {
          if (overlapsUnfinished(unfinished, childId, window)) {
            continue;
          }
          WatchSession session =
              WatchSession.schedule(schedule.id(), destination.id(), childId, window);
          if (sessions.insertIfAbsent(session)) {
            scheduleTasks(session, now);
            created++;
          }
        }
      }
    }
    return created;
  }

  private static boolean overlapsUnfinished(
      List<WatchSession> unfinished, ChildId childId, SessionWindow window) {
    return unfinished.stream()
        .filter(session -> session.childId().equals(childId))
        .anyMatch(session ->
            session.window().startsAt().isBefore(window.endsAt())
                && window.startsAt().isBefore(session.window().endsAt()));
  }

  private void scheduleTasks(WatchSession session, Instant now) {
    SessionWindow window = session.window();
    tasks.scheduleWindowOpened(
        session.id(), window.startsAt().isAfter(now) ? window.startsAt() : now);
    window
        .arrivalDeadline()
        .filter(deadline -> deadline.isAfter(now))
        .ifPresent(deadline -> tasks.scheduleArrivalDeadline(session.id(), deadline));
    tasks.scheduleWindowClosed(session.id(), window.endsAt());
  }

  /**
   * Orden estable por menor: dos transacciones que bloquean varios menores los toman en el mismo
   * orden y no pueden interbloquearse (deadlock).
   */
  private static List<WatchSession> byChild(List<WatchSession> unordered) {
    return unordered.stream()
        .sorted(java.util.Comparator.comparing((WatchSession s) -> s.childId().value()))
        .toList();
  }

  private void publish(List<DomainEvent> events) {
    if (!events.isEmpty()) {
      eventPublisher.publish(List.copyOf(events));
    }
  }

  @FunctionalInterface
  private interface SessionChange {
    Result<Void> apply(WatchSession session, Instant now);
  }
}
