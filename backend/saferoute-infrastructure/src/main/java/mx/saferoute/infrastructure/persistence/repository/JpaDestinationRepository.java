package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationIcon;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.destination.DestinationSchedule;
import mx.saferoute.domain.model.destination.DestinationScheduleId;
import mx.saferoute.domain.model.destination.DestinationStatus;
import mx.saferoute.domain.model.destination.Radius;
import mx.saferoute.domain.model.destination.Recurrence;
import mx.saferoute.domain.model.destination.ToleranceMinutes;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.infrastructure.persistence.entity.DestinationChildEntity;
import mx.saferoute.infrastructure.persistence.entity.DestinationEntity;
import mx.saferoute.infrastructure.persistence.entity.DestinationScheduleEntity;
import org.jspecify.annotations.Nullable;

/**
 * Agregado Destination sobre las tablas destination, destination_child y destination_schedule. La
 * baja es lógica (is_active); los horarios reemplazados quedan inactivos porque las sesiones los
 * referencian, y quitar un menor desactiva su fila (una por destino y menor,
 * uq_destination_child_destination_id_child_id).
 */
public final class JpaDestinationRepository implements DestinationRepository {

  private static final String WATCHABLE =
      "d.isActive = true AND d.status = 'active' AND dc.isActive = true";

  private final EntityManager entityManager;

  public JpaDestinationRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<Destination> findById(DestinationId destinationId) {
    return Optional.ofNullable(entityManager.find(DestinationEntity.class, destinationId.value()))
        .filter(DestinationEntity::isActive)
        .map(this::toDomain);
  }

  @Override
  public List<Destination> findByFamilyGroup(FamilyGroupId familyGroupId) {
    // destination_id es UUID v7: ordenar por él es ordenar por fecha de alta.
    return entityManager
        .createQuery(
            "SELECT d FROM DestinationEntity d WHERE d.familyGroupId = :id AND d.isActive = true"
                + " ORDER BY d.destinationId",
            DestinationEntity.class)
        .setParameter("id", familyGroupId.value())
        .getResultList()
        .stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  public List<Destination> findAllWatchable() {
    return entityManager
        .createQuery(
            "SELECT d FROM DestinationEntity d WHERE d.isActive = true AND d.status = 'active'"
                + " ORDER BY d.destinationId",
            DestinationEntity.class)
        .getResultList()
        .stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  public List<Destination> findWatchableByChild(ChildId childId) {
    return entityManager
        .createQuery(
            "SELECT d FROM DestinationEntity d, DestinationChildEntity dc"
                + " WHERE dc.destinationId = d.destinationId AND dc.childId = :childId AND "
                + WATCHABLE
                + " ORDER BY d.destinationId",
            DestinationEntity.class)
        .setParameter("childId", childId.value())
        .getResultList()
        .stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  public Map<ChildId, Long> countActiveByChild(
      Set<ChildId> childIds, @Nullable DestinationId excluding) {
    Map<ChildId, Long> counts = new HashMap<>();
    if (childIds.isEmpty()) {
      return counts;
    }
    List<Object[]> rows =
        entityManager
            .createQuery(
                "SELECT dc.childId, count(d) FROM DestinationEntity d, DestinationChildEntity dc"
                    + " WHERE dc.destinationId = d.destinationId AND dc.childId IN :childIds"
                    + " AND d.destinationId <> :excluding AND "
                    + WATCHABLE
                    + " GROUP BY dc.childId",
                Object[].class)
            .setParameter(
                "childIds", childIds.stream().map(ChildId::value).collect(Collectors.toSet()))
            // Sin destino que excluir se usa un identificador que no existe.
            .setParameter("excluding", excluding == null ? new UUID(0, 0) : excluding.value())
            .getResultList();
    for (Object[] row : rows) {
      counts.put(new ChildId((UUID) row[0]), (Long) row[1]);
    }
    return counts;
  }

  @Override
  public void save(Destination destination) {
    DestinationEntity entity =
        entityManager.find(DestinationEntity.class, destination.id().value());
    boolean isNew = entity == null;
    if (isNew) {
      entity = new DestinationEntity();
      entity.setDestinationId(destination.id().value());
      entity.setFamilyGroupId(destination.familyGroupId().value());
    }
    entity.setName(destination.name().value());
    entity.setIcon(destination.icon().name().toLowerCase(Locale.ROOT));
    entity.setAddress(destination.address().orElse(null));
    entity.setLatitude(coordinate(destination.center().latitude()));
    entity.setLongitude(coordinate(destination.center().longitude()));
    entity.setRadiusMeters(destination.radius().meters());
    entity.setTimeZoneId(destination.timeZone().getId());
    entity.setStatus(destination.status().name().toLowerCase(Locale.ROOT));
    entity.setConfigVersion(destination.configVersion());
    entity.setIsActive(destination.isActive());
    if (isNew) {
      entityManager.persist(entity);
    }
    saveChildren(destination);
    for (DestinationSchedule schedule : destination.schedules()) {
      saveSchedule(destination.id(), schedule);
    }
    // GeofenceSyncStore escribe destination_child con SQL directo: las filas deben existir ya.
    entityManager.flush();
  }

  private void saveChildren(Destination destination) {
    Map<UUID, DestinationChildEntity> existing =
        childRows(destination.id()).stream()
            .collect(Collectors.toMap(DestinationChildEntity::getChildId, row -> row));
    for (DestinationChildEntity row : existing.values()) {
      row.setIsActive(destination.isAssignedTo(new ChildId(row.getChildId())));
    }
    for (ChildId childId : destination.childIds()) {
      if (!existing.containsKey(childId.value())) {
        DestinationChildEntity row = new DestinationChildEntity();
        row.setDestinationChildId(UuidV7.next());
        row.setDestinationId(destination.id().value());
        row.setChildId(childId.value());
        row.setIsActive(true);
        entityManager.persist(row);
      }
    }
  }

  private void saveSchedule(DestinationId destinationId, DestinationSchedule schedule) {
    DestinationScheduleEntity entity =
        entityManager.find(DestinationScheduleEntity.class, schedule.id().value());
    if (entity == null) {
      entity = new DestinationScheduleEntity();
      entity.setDestinationScheduleId(schedule.id().value());
      entity.setDestinationId(destinationId.value());
      switch (schedule.recurrence()) {
        case Recurrence.Once once -> {
          entity.setRecurrenceType("once");
          entity.setSpecificDate(once.date());
        }
        case Recurrence.Weekly weekly -> {
          entity.setRecurrenceType("weekly");
          entity.setDaysOfWeek(
              weekly.days().stream()
                  .sorted()
                  .map(day -> (short) day.getValue())
                  .toArray(Short[]::new));
        }
      }
      entity.setWindowStartTime(schedule.windowStart());
      entity.setWindowEndTime(schedule.windowEnd());
      entity.setExpectedArrivalTime(schedule.expectedArrival().orElse(null));
      entity.setToleranceMinutes((short) schedule.tolerance().minutes());
      entity.setIsActive(schedule.isActive());
      entityManager.persist(entity);
      return;
    }
    // El horario es inmutable salvo su desactivación al reemplazar el destino.
    entity.setIsActive(schedule.isActive());
  }

  private List<DestinationChildEntity> childRows(DestinationId destinationId) {
    return entityManager
        .createQuery(
            "SELECT dc FROM DestinationChildEntity dc WHERE dc.destinationId = :id",
            DestinationChildEntity.class)
        .setParameter("id", destinationId.value())
        .getResultList();
  }

  private Destination toDomain(DestinationEntity entity) {
    DestinationId id = new DestinationId(entity.getDestinationId());
    Set<ChildId> childIds = new HashSet<>();
    for (DestinationChildEntity row : childRows(id)) {
      if (row.isActive()) {
        childIds.add(new ChildId(row.getChildId()));
      }
    }
    List<DestinationSchedule> schedules =
        entityManager
            .createQuery(
                "SELECT s FROM DestinationScheduleEntity s WHERE s.destinationId = :id"
                    + " ORDER BY s.destinationScheduleId",
                DestinationScheduleEntity.class)
            .setParameter("id", id.value())
            .getResultList()
            .stream()
            .map(JpaDestinationRepository::toDomain)
            .toList();
    return Destination.rehydrate(
        id,
        new FamilyGroupId(entity.getFamilyGroupId()),
        new DisplayName(entity.getName()),
        DestinationIcon.valueOf(entity.getIcon().toUpperCase(Locale.ROOT)),
        entity.getAddress(),
        new GeoPoint(entity.getLatitude().doubleValue(), entity.getLongitude().doubleValue()),
        new Radius(entity.getRadiusMeters()),
        ZoneId.of(entity.getTimeZoneId()),
        DestinationStatus.valueOf(entity.getStatus().toUpperCase(Locale.ROOT)),
        entity.getConfigVersion(),
        entity.isActive(),
        childIds,
        schedules);
  }

  private static DestinationSchedule toDomain(DestinationScheduleEntity entity) {
    Recurrence recurrence =
        "once".equals(entity.getRecurrenceType())
            ? new Recurrence.Once(Objects.requireNonNull(entity.getSpecificDate()))
            : new Recurrence.Weekly(
                Arrays.stream(Objects.requireNonNull(entity.getDaysOfWeek()))
                    .map(DayOfWeek::of)
                    .collect(Collectors.toSet()));
    return DestinationSchedule.rehydrate(
        new DestinationScheduleId(entity.getDestinationScheduleId()),
        recurrence,
        entity.getWindowStartTime(),
        entity.getWindowEndTime(),
        entity.getExpectedArrivalTime(),
        new ToleranceMinutes(entity.getToleranceMinutes()),
        entity.isActive());
  }

  /** numeric(9,6): seis decimales, unos 11 cm de precisión. */
  private static BigDecimal coordinate(double value) {
    return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP);
  }
}
