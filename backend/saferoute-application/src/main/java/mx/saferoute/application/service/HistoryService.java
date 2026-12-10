package mx.saferoute.application.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.HistoryPage;
import mx.saferoute.application.dto.HistoryQuery;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.SafetyEventQueries;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Historial de eventos (RF-052, CU-16): cronológico, por defecto del más reciente al más antiguo,
 * con filtros por menor, destino, tipo y fechas, y paginación por llave sobre (hora, evento) para
 * que una página no se desplace cuando llegan eventos nuevos. Incluye las consultas de ubicación
 * con el tutor que las hizo (RF-051). Solo hay 30 días de eventos (RNF-PRI-03): un rango que
 * empieza antes se recorta y la respuesta lo indica.
 */
public final class HistoryService {

  public static final Duration RETENTION = Duration.ofDays(30);
  public static final int MAX_PAGE_SIZE = 100;
  private static final Duration OPEN_END = Duration.ofDays(1);

  private final FamilyGroupRepository familyGroups;
  private final ChildRepository children;
  private final SafetyEventQueries queries;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public HistoryService(
      FamilyGroupRepository familyGroups,
      ChildRepository children,
      SafetyEventQueries queries,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.children = Objects.requireNonNull(children, "children");
    this.queries = Objects.requireNonNull(queries, "queries");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /** Historial de todo el grupo; {@code childId} del filtro lo restringe a un menor. */
  public Result<HistoryPage> groupHistory(
      GuardianId guardianId, FamilyGroupId familyGroupId, HistoryQuery query) {
    return unitOfWork.inTransaction(() -> {
      Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
      if (group.isFailure()) {
        return Result.failure(group.error());
      }
      List<ChildId> scope;
      if (query.childId() == null) {
        scope = children.findByFamilyGroup(familyGroupId).stream().map(Child::id).toList();
      } else {
        Optional<Child> child =
            children
                .findById(new ChildId(query.childId()))
                .filter(found -> found.familyGroupId().equals(familyGroupId));
        if (child.isEmpty()) {
          return Result.failure(Errors.Child.NOT_FOUND);
        }
        scope = List.of(child.get().id());
      }
      return page(scope, query);
    });
  }

  /** Historial de un menor (GET /children/{childId}/events, SDD §7.7). */
  public Result<HistoryPage> childHistory(
      GuardianId guardianId, ChildId childId, HistoryQuery query) {
    return unitOfWork.inTransaction(() -> {
      Optional<Child> child = children.findById(childId);
      if (child.isEmpty()) {
        return Result.failure(Errors.Child.NOT_FOUND);
      }
      Result<FamilyGroup> group = memberGroup(guardianId, child.get().familyGroupId());
      if (group.isFailure()) {
        return Result.failure(group.error());
      }
      return page(List.of(childId), query);
    });
  }

  private Result<HistoryPage> page(List<ChildId> scope, HistoryQuery query) {
    if (query.limit() < 1 || query.limit() > MAX_PAGE_SIZE) {
      return invalid("El límite debe estar entre 1 y " + MAX_PAGE_SIZE);
    }
    Result<Set<SafetyEventType>> types = types(query.types());
    if (types.isFailure()) {
      return Result.failure(types.error());
    }
    Result<Optional<SafetyEventQueries.Position>> after = decodeCursor(query.cursor());
    if (after.isFailure()) {
      return Result.failure(after.error());
    }
    Instant now = clock.instant();
    Instant availableFrom = now.minus(RETENTION);
    boolean isTruncated = query.from() != null && query.from().isBefore(availableFrom);
    Instant from = query.from() == null || isTruncated ? availableFrom : query.from();
    // Sin fecha final no hay límite superior: un evento puede llegar con hasta 2 min de desfase de
    // reloj por delante del servidor (SDD §8.2).
    Instant to = query.to() == null ? now.plus(OPEN_END) : query.to();
    if (!to.isAfter(from)) {
      return invalid("La fecha final debe ser posterior a la inicial y a la retención de 30 días");
    }
    if (scope.isEmpty()) {
      return Result.success(new HistoryPage(List.of(), null, availableFrom, isTruncated));
    }
    List<HistoryItem> items =
        queries.findHistory(
            scope,
            query.destinationId() == null ? null : new DestinationId(query.destinationId()),
            types.orElseThrow(),
            from,
            to,
            query.isAscending(),
            after.orElseThrow().orElse(null),
            query.limit() + 1);
    boolean hasMore = items.size() > query.limit();
    List<HistoryItem> page = hasMore ? items.subList(0, query.limit()) : items;
    return Result.success(
        new HistoryPage(
            page, hasMore ? encodeCursor(page.getLast()) : null, availableFrom, isTruncated));
  }

  private Result<FamilyGroup> memberGroup(GuardianId guardianId, FamilyGroupId familyGroupId) {
    Optional<FamilyGroup> group = familyGroups.findById(familyGroupId);
    if (group.isEmpty()) {
      return Result.failure(Errors.Family.NOT_FOUND);
    }
    return group.get().requireMember(guardianId).map(ignored -> group.get());
  }

  private static Result<Set<SafetyEventType>> types(Set<String> names) {
    Set<SafetyEventType> types = EnumSet.noneOf(SafetyEventType.class);
    for (String name : names) {
      try {
        types.add(SafetyEventType.valueOf(name.strip().toUpperCase(Locale.ROOT)));
      } catch (IllegalArgumentException e) {
        return invalid("Tipo de evento no reconocido: " + name);
      }
    }
    return Result.success(types);
  }

  /** Cursor opaco: hora y evento del último elemento, en Base64 URL. */
  static String encodeCursor(HistoryItem last) {
    String raw = last.occurredAt() + "|" + last.safetyEventId().value();
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }

  static Result<Optional<SafetyEventQueries.Position>> decodeCursor(@Nullable String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return Result.success(Optional.empty());
    }
    try {
      String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
      int separator = raw.indexOf('|');
      return Result.success(
          Optional.of(
              new SafetyEventQueries.Position(
                  Instant.parse(raw.substring(0, separator)),
                  UUID.fromString(raw.substring(separator + 1)))));
    } catch (IllegalArgumentException
        | DateTimeParseException
        | StringIndexOutOfBoundsException e) {
      return invalid("Cursor inválido");
    }
  }

  private static <T> Result<T> invalid(String description) {
    return Result.failure(Errors.Validation.INVALID_INPUT.withDescription(description));
  }
}
