package mx.saferoute.app.feature.events.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.Test;

/** Filtros del historial: fecha, menor, tipo, destino y orden (RF-052). */
public class HistoryFilterTest {

  private static final ZoneId MEXICO = ZoneId.of("America/Mexico_City");

  @Test
  public void fechas_enLaZonaDelTelefono_finExclusivoDelDiaSiguiente() {
    HistoryFilter filter =
        HistoryFilter.ALL.withDates(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9));

    assertEquals(Instant.parse("2026-11-02T06:00:00Z"), filter.from(MEXICO));
    assertEquals(Instant.parse("2026-11-10T06:00:00Z"), filter.to(MEXICO));
    assertNull(HistoryFilter.ALL.from(MEXICO));
    assertNull(HistoryFilter.ALL.to(MEXICO));
  }

  @Test
  public void fechas_finAntesDelInicio_seRechaza() {
    assertThrows(
        IllegalArgumentException.class,
        () -> HistoryFilter.ALL.withDates(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 1)));
  }

  @Test
  public void toggle_categoria_agregaYQuitaSusTipos() {
    HistoryFilter arrivals = HistoryFilter.ALL.toggle(EventType.Category.ARRIVALS);
    assertEquals(Set.of(EventType.ARRIVAL, EventType.LATE_ARRIVAL), arrivals.types());
    assertTrue(arrivals.isSelected(EventType.Category.ARRIVALS));
    assertFalse(arrivals.isSelected(EventType.Category.DEPARTURES));

    HistoryFilter both = arrivals.toggle(EventType.Category.RE_ENTRIES);
    assertEquals(List.of("ARRIVAL", "LATE_ARRIVAL", "RETURN"), both.typeNames());

    assertEquals(Set.of(EventType.RETURN), both.toggle(EventType.Category.ARRIVALS).types());
    assertTrue(HistoryFilter.ALL.typeNames().isEmpty());
  }

  @Test
  public void otrosFiltros_seCombinanYMarcanFiltrado() {
    assertFalse(HistoryFilter.ALL.isFiltered());
    assertEquals("desc", HistoryFilter.ALL.sort());
    HistoryFilter filter =
        HistoryFilter.ALL.withChild("c1").withDestination("d1").withAscending(true);
    assertEquals("c1", filter.childId());
    assertEquals("d1", filter.destinationId());
    assertEquals("asc", filter.sort());
    assertTrue(filter.isFiltered());
    assertTrue(HistoryFilter.ALL.withChild("c1").isFiltered());
    assertTrue(HistoryFilter.ALL.withDestination("d1").isFiltered());
    assertTrue(HistoryFilter.ALL.withDates(LocalDate.of(2026, 11, 1), null).isFiltered());
    assertTrue(HistoryFilter.ALL.withDates(null, LocalDate.of(2026, 11, 1)).isFiltered());
    assertTrue(HistoryFilter.ALL.toggle(EventType.Category.DEVICE).isFiltered());
    assertFalse(HistoryFilter.ALL.withAscending(true).isFiltered());
  }

  @Test
  public void eventType_valoresDesconocidos_sonUnknown() {
    assertEquals(EventType.NO_ARRIVAL, EventType.from("NO_ARRIVAL"));
    assertEquals(EventType.UNKNOWN, EventType.from("TELEPORT"));
    assertEquals(EventType.UNKNOWN, EventType.from(null));
    assertEquals(
        Set.of(EventType.LOCATION_QUERY), EventType.Category.LOCATION_QUERIES.types());
  }
}
