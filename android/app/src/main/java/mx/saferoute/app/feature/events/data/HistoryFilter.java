package mx.saferoute.app.feature.events.data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Filtros del historial (RF-052): menor, destino, tipos y días, en la zona del teléfono. Sin tipos
 * se muestran todos; {@code toDate} es inclusivo.
 */
public record HistoryFilter(
    @Nullable String childId,
    @Nullable String destinationId,
    Set<EventType> types,
    @Nullable LocalDate fromDate,
    @Nullable LocalDate toDate,
    boolean isAscending) {

  public static final HistoryFilter ALL = new HistoryFilter(null, null, Set.of(), null, null, false);

  public HistoryFilter {
    types = types.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(types));
    if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
      throw new IllegalArgumentException("toDate antes de fromDate");
    }
  }

  public HistoryFilter withChild(@Nullable String id) {
    return new HistoryFilter(id, destinationId, types, fromDate, toDate, isAscending);
  }

  public HistoryFilter withDestination(@Nullable String id) {
    return new HistoryFilter(childId, id, types, fromDate, toDate, isAscending);
  }

  public HistoryFilter withDates(@Nullable LocalDate from, @Nullable LocalDate to) {
    return new HistoryFilter(childId, destinationId, types, from, to, isAscending);
  }

  public HistoryFilter withAscending(boolean ascending) {
    return new HistoryFilter(childId, destinationId, types, fromDate, toDate, ascending);
  }

  /** Activa o desactiva todos los tipos de una categoría. */
  public HistoryFilter toggle(EventType.Category category) {
    Set<EventType> next = types.isEmpty() ? EnumSet.noneOf(EventType.class) : EnumSet.copyOf(types);
    if (next.containsAll(category.types())) {
      next.removeAll(category.types());
    } else {
      next.addAll(category.types());
    }
    return new HistoryFilter(childId, destinationId, next, fromDate, toDate, isAscending);
  }

  public boolean isSelected(EventType.Category category) {
    return types.containsAll(category.types());
  }

  /** Inicio del rango (inclusivo); nulo = desde el inicio de la retención. */
  public @Nullable Instant from(ZoneId zone) {
    return fromDate == null ? null : fromDate.atStartOfDay(zone).toInstant();
  }

  /** Fin del rango (exclusivo): el inicio del día siguiente a {@code toDate}. */
  public @Nullable Instant to(ZoneId zone) {
    return toDate == null ? null : toDate.plusDays(1).atStartOfDay(zone).toInstant();
  }

  /** Nombres de los tipos para el parámetro {@code type} del API, en orden estable. */
  public List<String> typeNames() {
    List<String> names = new ArrayList<>();
    for (EventType type : EventType.values()) {
      if (types.contains(type)) {
        names.add(type.name());
      }
    }
    return names;
  }

  public String sort() {
    return isAscending ? "asc" : "desc";
  }

  public boolean isFiltered() {
    return childId != null
        || destinationId != null
        || !types.isEmpty()
        || fromDate != null
        || toDate != null;
  }
}
