package mx.saferoute.app.feature.dashboard.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.Test;

/** Periodos parciales, escala y totales de las estadísticas (RF-055). */
public class StatisticsTest {

  private static final ZoneId MEXICO = ZoneId.of("America/Mexico_City");

  private static Statistics.Bucket bucket(String start, long total) {
    return new Statistics.Bucket(
        LocalDate.parse(start), new EventCounts(total, 1, 1, 2, 3, 4, 5));
  }

  @Test
  public void isPartial_periodoQueEmpiezaAntesDeLaRetencion_esParcial() {
    Statistics month =
        new Statistics(
            StatisticsPeriod.MONTH,
            MEXICO,
            Instant.parse("2026-10-10T18:00:00Z"),
            List.of(bucket("2026-10-01", 4), bucket("2026-11-01", 9)));

    assertTrue(month.isPartial(month.buckets().get(0)));
    assertFalse(month.isPartial(month.buckets().get(1)));
    assertEquals(9, month.maxTotal());
    EventCounts sum = month.sum();
    assertEquals(13, sum.total());
    assertEquals(2, sum.arrivals());
    assertEquals(8, sum.reEntries());
    assertEquals(10, sum.deviceAlerts());
  }

  @Test
  public void maxTotal_sinPeriodos_esCero() {
    Statistics empty =
        new Statistics(StatisticsPeriod.DAY, MEXICO, Instant.EPOCH, List.of());
    assertEquals(0, empty.maxTotal());
    assertEquals(EventCounts.ZERO, empty.sum());
  }

  @Test
  public void childState_valoresDelApi_seInterpretanYLasAlertasSeDistinguen() {
    assertEquals(ChildState.ON_THE_WAY, ChildState.from("on_the_way"));
    assertEquals(ChildState.UNKNOWN, ChildState.from(null));
    assertEquals(ChildState.UNKNOWN, ChildState.from("flying"));
    assertEquals("no_window", ChildState.NO_WINDOW.apiValue());
    assertTrue(ChildState.OVERDUE.isAlert());
    assertTrue(ChildState.OFFLINE.isAlert());
    assertFalse(ChildState.AT_DESTINATION.isAlert());
    assertEquals("week", StatisticsPeriod.WEEK.apiValue());
  }

  @Test
  public void deviceState_permisosOBateria_requierenAtencion() {
    var ok = new ChildStatus.DeviceState("always", true, true, "active", 50, null);
    assertFalse(ok.needsAttention());
    assertTrue(new ChildStatus.DeviceState("while_in_use", true, true, "active", 50, null).needsAttention());
    assertTrue(new ChildStatus.DeviceState("always", false, true, "active", 50, null).needsAttention());
    assertTrue(new ChildStatus.DeviceState("always", true, false, "active", 50, null).needsAttention());
    var low = new ChildStatus.DeviceState("always", true, true, "active", 15, null);
    assertTrue(low.isBatteryLow());
    assertTrue(low.needsAttention());
    assertFalse(new ChildStatus.DeviceState("always", true, true, "active", null, null).isBatteryLow());
    assertEquals(null, NamedOption.nameOf(List.of(), null));
    assertEquals("A", NamedOption.nameOf(List.of(new NamedOption("1", "A")), "1"));
    assertEquals(null, NamedOption.nameOf(List.of(new NamedOption("1", "A")), "2"));
  }
}
